package nz.myinspection.app.export.backup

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
fun DocumentBackupResult.outcome(): BackupOutcome = BackupOutcome.INTERRUPTED
