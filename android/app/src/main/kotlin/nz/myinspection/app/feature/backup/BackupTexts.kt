package nz.myinspection.app.feature.backup

import nz.myinspection.app.export.backup.BackupOutcome
import nz.myinspection.app.export.backup.BackupPhase

/** The texts of a backup run, all in this place. The app shows English only. A later language takes the place of this object. */
object BackupTexts {
    fun phase(phase: BackupPhase): String = when (phase) {
        BackupPhase.PREPARING -> "Preparing"
        BackupPhase.ENCRYPTING -> "Encrypting"
        BackupPhase.WRITING -> "Writing"
        BackupPhase.VERIFYING -> "Verifying"
    }

    /** What the user reads about an attempt that ended. */
    fun outcome(outcome: BackupOutcome): String = when (outcome) {
        BackupOutcome.VERIFIED -> "Encrypted backup verified"
        BackupOutcome.INTERRUPTED -> "The backup was interrupted"
        BackupOutcome.PROVIDER_UNAVAILABLE -> "Backup provider unavailable"
        BackupOutcome.ACCESS_DENIED -> "The app was not allowed to use the backup file"
        BackupOutcome.DESTINATION_FULL -> "Not enough space for the backup in the folder you chose"
        BackupOutcome.DOCUMENT_NOT_EMPTY -> "The file you chose already has content, so the app did not change it"
        BackupOutcome.CHECK_FAILED -> "The backup did not pass the check"
        BackupOutcome.DATA_NOT_READ -> "The app could not copy its data. This device may be full"
        BackupOutcome.FILES_MISSING -> "Photo or audio files are missing on this device, so the backup would not be complete"
        BackupOutcome.DATABASE_DAMAGED -> "The data on this device did not pass the check. Keep your earlier backups"
        BackupOutcome.NOT_STARTED -> "The backup did not start. Another backup may be running"
        BackupOutcome.UNEXPECTED -> "The backup stopped because of an error in the app"
    }

    /** The label of the one recovery action, or null after a verified backup. */
    fun recovery(outcome: BackupOutcome): String? = when (outcome) {
        BackupOutcome.VERIFIED -> null
        BackupOutcome.ACCESS_DENIED, BackupOutcome.DESTINATION_FULL -> "Choose another folder"
        BackupOutcome.INTERRUPTED, BackupOutcome.PROVIDER_UNAVAILABLE, BackupOutcome.DOCUMENT_NOT_EMPTY, BackupOutcome.CHECK_FAILED, BackupOutcome.DATA_NOT_READ,
        BackupOutcome.FILES_MISSING, BackupOutcome.DATABASE_DAMAGED, BackupOutcome.NOT_STARTED, BackupOutcome.UNEXPECTED -> "Try again"
    }

    /** For an attempt with an unfinished document. [name] is null or blank if the provider gave none. */
    fun unfinished(name: String?): String =
        "The app could not confirm that ${name?.takeUnless(String::isBlank) ?: "the file you chose"} is a complete backup. It does not delete the file. Delete it yourself if you do not need it"

    /** For an attempt whose private files stay. */
    const val FILES_STAY = "A private copy of your data may still be in the app. The next backup tries to delete it"

    const val NOTIFICATION_CHANNEL = "Backups"
    const val NOTIFICATION = "Backup in progress"
}
