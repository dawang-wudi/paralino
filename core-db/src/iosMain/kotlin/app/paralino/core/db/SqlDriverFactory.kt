package app.paralino.core.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.NativeSQLiteDriver
import app.paralino.core.db.logs.AppLogsDatabase
import app.paralino.core.db.main.AppMainDatabase
import app.paralino.core.models.AppBuildConfig
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

actual class SqlDriverFactory(private val appBuildConfig: AppBuildConfig) {
    actual fun createMainDatabaseBuilder(): RoomDatabase.Builder<AppMainDatabase> {
        val dbFile = databaseDirectory().let { "$it/paralino_main.db" }

        return Room.databaseBuilder<AppMainDatabase>(
            name = dbFile
        )
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
    }

    actual fun createLogsDatabaseBuilder(): RoomDatabase.Builder<AppLogsDatabase> {
        val dbFile = databaseDirectory().let { "$it/paralino_logs.db" }

        return Room.databaseBuilder<AppLogsDatabase>(
            name = dbFile
        )
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
    }

    /**
     * Prefer the shared app-group container so the app and its extensions see the same
     * database. Sideloaded / self-signed builds are installed without the
     * "com.apple.security.application-groups" entitlement, in which case the container
     * URL is null and the previous implementation crashed on launch. Fall back to the
     * app's own Documents directory instead.
     */
    private fun databaseDirectory(): String {
        val fileManager = NSFileManager.defaultManager
        val groupDirectory = fileManager
            .containerURLForSecurityApplicationGroupIdentifier(groupIdentifier = appBuildConfig.iOSAppGroup)
            ?.path
        if (groupDirectory != null) {
            return groupDirectory
        }

        val documentsDirectory = NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true
        ).firstOrNull() as? String

        return requireNotNull(documentsDirectory) { "Unable to resolve a database directory" }
    }
}
