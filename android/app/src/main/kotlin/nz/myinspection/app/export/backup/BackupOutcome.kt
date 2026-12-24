package nz.myinspection.app.export.backup

import nz.myinspection.core.application.*
import nz.myinspection.core.media.archive.ArchiveReceiptFailure

/** How an attempt at a backup ended. The names are for storage, so do not rename one. */
enum class BackupOutcome {
    VERIFIED,
    /** The process ended before the attempt did. */
    INTERRUPTED,
    PROVIDER_UNAVAILABLE, ACCESS_DENIED, DESTINATION_FULL, DOCUMENT_NOT_EMPTY,
    /** The archive could not be made whole, for example because a file changed, or the document holds other bytes than the archive. */
    CHECK_FAILED,
    /** The app could not copy or read its own data, for example on a full phone. */
    DATA_NOT_READ,
    FILES_MISSING, DATABASE_DAMAGED,
    /** Another backup of the app ran, or the app gives no more access to its data. */
    NOT_STARTED,
    UNEXPECTED,
}

/** The one outcome of this result. */
fun DocumentBackupResult.outcome(): BackupOutcome = when (val result = backup.getOrNull()?.result) {
    null -> BackupOutcome.UNEXPECTED
    is FullBackupResult.Verified -> BackupOutcome.VERIFIED
    FullBackupResult.NotStarted -> BackupOutcome.NOT_STARTED
    is FullBackupResult.NoSnapshot -> when (result.problem) {
        is DataSnapshot.MissingFiles -> BackupOutcome.FILES_MISSING
        DataSnapshot.Failed -> BackupOutcome.DATA_NOT_READ
        DataSnapshot.DamagedDatabase -> BackupOutcome.DATABASE_DAMAGED
    }
    is FullBackupResult.Failed -> when (result.failure) {
        ArchiveReceiptFailure.VERIFY_READBACK_MISMATCH -> BackupOutcome.CHECK_FAILED
        ArchiveReceiptFailure.VERIFY_UNAVAILABLE -> when (failure) {
            DocumentFailure.UNAVAILABLE -> BackupOutcome.PROVIDER_UNAVAILABLE
            DocumentFailure.ACCESS_DENIED -> BackupOutcome.ACCESS_DENIED
            DocumentFailure.FULL -> BackupOutcome.DESTINATION_FULL
            DocumentFailure.NOT_EMPTY -> BackupOutcome.DOCUMENT_NOT_EMPTY
            null -> BackupOutcome.DATA_NOT_READ
        }
        ArchiveReceiptFailure.RECEIPT_INCOMPLETE, ArchiveReceiptFailure.VERIFY_IDENTITY_MISMATCH -> BackupOutcome.UNEXPECTED
    }
}
