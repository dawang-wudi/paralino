package app.paralino.core.db

import android.content.Context
import android.provider.Settings as AndroidSettings
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

actual class AppPrefsProvider(context: Context) {
    // lite: 安卓卸载会清掉 EncryptedSharedPreferences -> deviceIdSeed 丢失 -> 重新登录被当成新设备。
    // ANDROID_ID 对同一签名 key 在卸载重装后保持不变，用它做 deviceIdSeed 的兜底（iOS 用 Keychain 本就没有这个问题）。
    private val stableDeviceSeed: String =
        (AndroidSettings.Secure.getString(context.contentResolver, AndroidSettings.Secure.ANDROID_ID) ?: "")
            .takeIf { it.isNotBlank() }
            ?.let { "androidid:$it" }
            ?: ""

    actual val userSettings: Settings = SharedPreferencesSettings(
        EncryptedSharedPreferences(context, "paralino_prefs_user", MasterKey(context))
    )

    private val appSettingsBase: Settings = SharedPreferencesSettings(
        EncryptedSharedPreferences(context, "paralino_prefs_app", MasterKey(context))
    )

    actual val appSettings: Settings = object : Settings by appSettingsBase {
        override fun getString(key: String, defaultValue: String): String {
            val stored = appSettingsBase.getString(key, defaultValue)
            if (stored.isBlank() && stableDeviceSeed.isNotBlank() && key == "prefs.device.ID.seed") {
                return stableDeviceSeed
            }
            return stored
        }
    }
}
