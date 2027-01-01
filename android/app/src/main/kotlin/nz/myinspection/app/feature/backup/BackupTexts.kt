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

    /** For an attempt with an unfinished document. [name] is null or blank if the provider gave none. After an end that nobody knows, the receipt of the backup can be stored. */
    fun unfinished(name: String?, outcome: BackupOutcome): String =
        "The app could not confirm that ${name?.takeUnless(String::isBlank) ?: "the file you chose"} is a complete backup. It does not delete the file. ${if (outcome in listOf(BackupOutcome.INTERRUPTED, BackupOutcome.UNEXPECTED)) "Keep the file until a new backup is verified, because it can be your last good backup" else "Delete it yourself if you do not need it"}"

    /** For an attempt whose private files stay. */
    const val FILES_STAY = "A private copy of your data may still be in the app. The next backup tries to delete it"

    /** The page Backup. */
    const val LAST_VERIFIED = "Last verified backup"
    const val LATEST_ATTEMPT = "Latest attempt"
    const val CONTENT = "What a backup holds"
    val CONTENTS = listOf("Includes all app data and media", "Settings and report PDFs are not in the backup", "Backups are encrypted")

    /** The form for the password of one backup. */
    const val BACK_UP = "Back up now"
    const val CHOOSE = "Choose destination"
    const val NO_RECOVERY = "There is no password recovery"
    const val FIRST_ENTRY = "Backup password"
    const val SECOND_ENTRY = "Repeat the password"
    const val DISCARD_QUESTION = "Discard the password?"
    const val DISCARD_LOSS = "The password that you entered on this page will be lost."
    const val DISCARD = "Discard password"
    fun problem(problem: PasswordProblem): String = when (problem) {
        PasswordProblem.EMPTY -> "Enter a password"
        PasswordProblem.DIFFERENT -> "The two passwords are different"
    }

    /** The row of the last verified backup. */
    const val NO_BACKUP = "No verified backup yet"
    const val LAST_NOT_READ = "Couldn’t read the record of the last verified backup. This did not check the backup file itself."
    const val SCOPE = "All app data"
    fun dataTime(time: String): String = "Data up to $time"
    /** [inspections] is null if this device does not know the number. */
    fun counts(inspections: Int?, photoFiles: Int): String = listOfNotNull(inspections?.let { count(it, "inspection") }, count(photoFiles, "photo file")).joinToString()
    fun document(name: String): String = "File: $name"
    private fun count(n: Int, one: String) = if (n == 1) "1 $one" else "$n ${one}s"

    /** The row of the latest attempt. */
    const val NO_ATTEMPT = "No record of a backup attempt"
    fun started(time: String): String = "Started $time"

    /** For a document that no backup is known to have written to. [name] is null or blank if the provider gave none. */
    fun unused(name: String?): String =
        "The app has no record that this attempt wrote to ${name?.takeUnless(String::isBlank) ?: "the file you chose"}. If that file is empty, you can delete it"
    fun start(problem: StartProblem): String = when (problem) {
        StartProblem.APP_FOLDER -> "No backup started. Android deletes this folder when you remove the app or delete its data. Choose another folder"
        StartProblem.NO_PASSWORD -> "No backup started. Enter the same password in both fields"
        StartProblem.NO_PICKER -> "No backup started. Android found no app that can make a new file"
        StartProblem.BUSY -> "No backup started, because another one was not finished. Enter the password again"
    }

    const val NOTIFICATION_CHANNEL = "Backups"
    const val NOTIFICATION = "Backup in progress"
}
