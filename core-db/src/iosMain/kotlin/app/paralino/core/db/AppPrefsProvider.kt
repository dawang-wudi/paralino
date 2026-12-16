package app.paralino.core.db

import app.paralino.core.models.AppBuildConfig
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings
import com.russhwolf.settings.Settings
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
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

    private val _userSetting = KeychainSettingsFix(
        service = "paralino_prefs_user",
        accessGroup = sharedAccessGroup
    )
    private val _appSettings = KeychainSettingsFix(
        service = "paralino_prefs_app",
        accessGroup = sharedAccessGroup
    )

    @OptIn(ExperimentalSettingsImplementation::class)
    actual val userSettings: Settings = _userSetting.settings

    @OptIn(ExperimentalSettingsImplementation::class)
    actual val appSettings: Settings = _appSettings.settings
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
