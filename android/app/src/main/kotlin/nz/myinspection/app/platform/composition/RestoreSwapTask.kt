package nz.myinspection.app.platform.composition

import app.cash.sqldelight.db.SqlDriver
import java.io.File
import nz.myinspection.app.platform.AppStorageEnvironment
import nz.myinspection.app.platform.AppStoragePolicy
import nz.myinspection.app.platform.SecureStorageNamespace.RESTORE_JOURNAL
import nz.myinspection.app.platform.SecureStorageNamespace.STAGING_METADATA
import nz.myinspection.core.application.*

/** Finishes a restore before the database opens. If [swap] cannot find its folders, an unfinished restore can be in them, so the database stays closed. */
internal class RestoreSwapTask(private val swap: () -> RestoreSwap) : StartupRecoveryTask {
    override val name = "restore-journal"
    /** The swap of the last run, which knows how a restore ended. */
    var ran: RestoreSwap? = null; private set
    override fun run(): RecoveryStatus = try { swap().also { ran = it }.run() } catch (_: Exception) { RecoveryStatus.PENDING }
}

/** The swap of the app on its live [database] and [media]. The markers of the report import lie beside the two staging folders, and no swap touches them. */
internal fun restoreSwap(environment: AppStorageEnvironment, database: File, media: File, syncDirectory: (File) -> Unit, open: (File) -> SqlDriver): RestoreSwap {
    val policy = AppStoragePolicy(environment); val staging = policy.location(STAGING_METADATA).directory
    // The free space comes from a folder that exists: Android reports 0 bytes for one that does not.
    return RestoreSwap(database, media, policy.location(RESTORE_JOURNAL).directory, listOf("restore", "backup").map { File(staging, it) },
        { environment.usableBytes(checkNotNull(media.parentFile)) }, syncDirectory, open)
}
