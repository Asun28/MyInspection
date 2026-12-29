package nz.myinspection.app.platform.composition

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import nz.myinspection.app.export.backup.AndroidDocuments
import nz.myinspection.app.export.backup.DocumentBackup
import nz.myinspection.app.feature.backup.*
import nz.myinspection.app.media.PhotoRuntimeStorage
import nz.myinspection.app.platform.*
import nz.myinspection.core.application.*
import nz.myinspection.core.db.SystemClockMs

/** The backup run of [assembly], which has [database] open. Blocking: it reads the latest attempt. A backup finds its folders when it starts, so a storage that the policy refuses ends that backup and not the app. */
internal fun backupRun(app: Context, assembly: ApplicationAssembly, database: File): BackupRun {
    val full = assembly.fullBackup()
    return BackupRun({ access ->
        val files = backupFiles(AndroidAppStorageEnvironment(app), database, PhotoRuntimeStorage.from(app).mediaRoot) { file -> appDatabaseDriver(app, file.path) }
        DocumentBackup(full, files, checkNotNull(app.packageManager.getPackageInfo(app.packageName, 0).versionName), access)
    }, AndroidDocuments(app.contentResolver), BackupAttemptStore.from(app), BackupDetailsStore.from(app), SystemClockMs,
        OneRun({ Thread(it, "backup").apply { isDaemon = false }.start() }, { BackupService.during(app, it) }))
}

/** A backup empties its staging folder. So it gets one of its own, which [restoreSwap] also empties, and never the folder above it. */
internal fun backupFiles(environment: AppStorageEnvironment, database: File, media: File, open: (File) -> SqlDriver) =
    AppDataFiles(database, media, File(AppStoragePolicy(environment).location(SecureStorageNamespace.STAGING_METADATA).directory, "backup"), open)
