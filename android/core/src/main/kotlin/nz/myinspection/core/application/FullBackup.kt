package nz.myinspection.core.application

import java.io.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.media.archive.*

sealed interface FullBackupResult {
    /** The archive was read back whole and equals what was written. Its receipt is stored. [inspections] is the number of the snapshot. */
    data class Verified(val receiptId: String, val inspections: Int) : FullBackupResult
    data class Failed(val failure: ArchiveReceiptFailure) : FullBackupResult
    /** The data on this phone gave no snapshot. Nothing was written to the destination. */
    data class NoSnapshot(val problem: DataSnapshot.Problem) : FullBackupResult
    /** Another backup runs, or the assembly is retired. */
    data object NotStarted : FullBackupResult
}

/** [filesStay]: something could not be deleted, so a copy of the database can still be in the staging folder. */
data class FullBackupRun(val result: FullBackupResult, val filesStay: Boolean)

/** Writes all data of the app as one encrypted archive and verifies it. Blocking: call it off the main thread.
 *  The caller names the database file that the app has open, and clears the passphrase after the run. */
fun interface FullBackup {
    fun run(files: AppDataFiles, store: ArchiveStore, target: ArchiveIdentity, passphrase: CharArray, appVersion: String): FullBackupRun
}

/** The full backup of this assembly. A run holds the staging folder, so a second run beside it does not start. */
fun ApplicationAssembly.fullBackup(): FullBackup = fullBackup { StagingFolder.claim(it) }

internal fun ApplicationAssembly.fullBackup(claim: (File) -> StagingFolder?) = FullBackup { files, store, target, passphrase, appVersion ->
    val run = claim(files.staging)?.use { staging ->
        gatedWrite {
            val result = try { staging.fill { folder -> backUp(files, folder, store, target, passphrase, appVersion) } }
                catch (_: IOException) { FullBackupResult.NoSnapshot(DataSnapshot.Failed) } // the folder could not be emptied or made
            FullBackupRun(result, filesStay = !staging.clear())
        }
    }
    if (run is GatedWrite.Done) run.value else FullBackupRun(FullBackupResult.NotStarted, filesStay = false)
}

/** Throws no IOException: the snapshot and the service return theirs as a result. */
private fun ApplicationAssembly.backUp(files: AppDataFiles, folder: File, store: ArchiveStore, target: ArchiveIdentity, passphrase: CharArray, appVersion: String): FullBackupResult {
    val ready = when (val snapshot = takeSnapshot(files, folder)) {
        is DataSnapshot.Problem -> return FullBackupResult.NoSnapshot(snapshot)
        is DataSnapshot.Ready -> snapshot
    }
    val receipt = VerifiedArchiveReceiptService(database, store, clock, ids).createVerifiedReceipt(target, BackupScope.Full, passphrase) {
        BackupWriter.write(it, passphrase, BackupScope.Full, clock.nowMs(), appVersion, ready.sources)
    }
    return when (receipt) {
        is ArchiveReceiptResult.Recorded -> FullBackupResult.Verified(receipt.receiptId, ready.inspections)
        is ArchiveReceiptResult.Rejected -> FullBackupResult.Failed(receipt.failure)
    }
}
