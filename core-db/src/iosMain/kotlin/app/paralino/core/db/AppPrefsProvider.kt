package app.paralino.core.db

import app.paralino.core.models.AppBuildConfig
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSUserDefaults
import platform.Security.kSecAttrAccessGroup
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.Cleaner
import kotlin.native.ref.createCleaner

actual class AppPrefsProvider(appBuildConfig: AppBuildConfig) {

    /**
     * Normally the items live in the shared keychain group owned by the signing team.
     * Sideloaded / self-signed builds don't have that entitlement, so the computed
     * "<team-id>.<bundle-id>.SharedItems" group would be invalid and every keychain
     * call would fail with errSecMissingEntitlement (-34018). In that case we simply
     * fall back to the app's default keychain access group.
     */
    private val sharedAccessGroup: String? = appBuildConfig.iOSTeamId
        .takeIf { it.isNotBlank() }
        ?.let { teamId -> "$teamId.${appBuildConfig.appPackageName}.SharedItems" }

    /**
     * Sideloaded / unsigned builds may have no keychain entitlement at all (errSecMissingEntitlement,
     * -34018). Constructing AppPrefs would then throw and take the whole app down on launch, so
     * probe the keychain once and fall back to NSUserDefaults when it is not usable.
     */
    private val keychainUsable: Boolean = try {
        val probe = KeychainSettingsFix(service = "paralino_prefs_probe", accessGroup = sharedAccessGroup)
        probe.settings.putString("probe", "1")
        val ok = probe.settings.getStringOrNull("probe") == "1"
        probe.settings.remove("probe")
        ok
    } catch (t: Throwable) {
        println("AppPrefsProvider: keychain unavailable (${t.message}) - falling back to NSUserDefaults")
        false
    }

    private val _userSetting = KeychainSettingsFix(
        service = "paralino_prefs_user",
        accessGroup = sharedAccessGroup
    )
    private val _appSettings = KeychainSettingsFix(
        service = "paralino_prefs_app",
        accessGroup = sharedAccessGroup
    )

    @OptIn(ExperimentalSettingsImplementation::class)
    private fun userDefaultsSettings(suite: String): Settings =
        NSUserDefaultsSettings(NSUserDefaults(suiteName = suite)!!)

    @OptIn(ExperimentalSettingsImplementation::class)
    actual val userSettings: Settings = if (keychainUsable) _userSetting.settings
        else userDefaultsSettings("paralino_prefs_user")

    @OptIn(ExperimentalSettingsImplementation::class)
    actual val appSettings: Settings = if (keychainUsable) _appSettings.settings
        else userDefaultsSettings("paralino_prefs_app")
}


/**
 * Temporary solution
 * Copy of: https://github.com/russhwolf/multiplatform-settings/blob/main/multiplatform-settings/src/appleMain/kotlin/com/russhwolf/settings/KeychainSettings.kt
 * Added kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly options to saving and updating data
 * Added kSecAttrAccessGroup to specific app group to share keychain items
 * Falls back to the default keychain access group when no shared group is available
 * TODO remove when and if support is added directly to library
 */

@OptIn(
    ExperimentalForeignApi::class,
    ExperimentalSettingsApi::class,
    ExperimentalSettingsImplementation::class
)
private class KeychainSettingsFix(service: String, accessGroup: String?) {

    @OptIn(ExperimentalNativeApi::class)
    private val serviceCleaner: Cleaner?

    @OptIn(ExperimentalNativeApi::class)
    private val groupCleaner: Cleaner?

    val settings: KeychainSettings

    init {
        val cfService = CFBridgingRetain(service)
        val cfGroup = accessGroup?.let { group -> CFBridgingRetain(group) }

        settings = if (cfGroup == null) {
            KeychainSettings(
                kSecClass to kSecClassGenericPassword,
                kSecAttrService to cfService,
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            )
        } else {
            KeychainSettings(
                kSecClass to kSecClassGenericPassword,
                kSecAttrService to cfService,
                kSecAttrAccessGroup to cfGroup,
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            )
        }

        @OptIn(ExperimentalNativeApi::class)
        serviceCleaner = createCleaner(cfService) { CFBridgingRelease(it) }

        @OptIn(ExperimentalNativeApi::class)
        groupCleaner = cfGroup?.let { group -> createCleaner(group) { CFBridgingRelease(it) } }
    }
}
