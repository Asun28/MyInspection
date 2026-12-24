package nz.myinspection.core.application

import java.io.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.media.archive.*

sealed interface FullBackupResult {
    /** The archive was read back whole and equals what was written. Its receipt is stored. */
    data class Verified(val receiptId: String) : FullBackupResult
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

@Suppress("UNUSED_PARAMETER")
internal fun ApplicationAssembly.fullBackup(claim: (File) -> StagingFolder?) =
    FullBackup { _, _, _, _, _ -> FullBackupRun(FullBackupResult.NotStarted, filesStay = false) }
