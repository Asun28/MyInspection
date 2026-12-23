package nz.myinspection.core.application

import nz.myinspection.core.backup.format.BackupFormat

/**
 * A backup of all app data that was read back and matched. [archiveStartedAtMs] is not the time of the data: the copy of
 * the database is older. [photoFiles] counts files, so two photos that share a file count once.
 */
data class VerifiedBackup(val receiptId: String, val verifiedAtMs: Long, val archiveStartedAtMs: Long, val photoFiles: Int)

/** Reads the receipts of the backups. Blocking: call it off the main thread. */
fun interface BackupStatus {
    /** The backup of all app data with the latest verification that is not revoked and not after the clock, or null. */
    fun lastVerified(): VerifiedBackup?
}

/** The backup status of this assembly. */
fun ApplicationAssembly.backupStatus(): BackupStatus = BackupStatus {
    val queries = database.mediaArchiveQueries
    val now = clock.nowMs()
    queries.selectAllVerifiedBackupReceipts().executeAsList()
        .filter { it.scope_kind == "full" && it.revoked_at == null && it.verified_at <= now }
        .maxWithOrNull(compareBy({ it.verified_at }, { it.id }))
        ?.let { receipt ->
            val files = queries.selectVerifiedBackupReceiptEntries(receipt.id).executeAsList()
            VerifiedBackup(receipt.id, receipt.verified_at, receipt.exported_at,
                files.count { it.rel_path.startsWith(BackupFormat.PHOTOS_AREA) })
        }
}
