package nz.myinspection.app.feature.backup

import nz.myinspection.app.export.backup.BackupOutcome
import nz.myinspection.app.export.backup.BackupPhase

/** The texts of a backup run, all in this place. The app shows English only. A later language takes the place of this object. */
object BackupTexts {
    fun phase(phase: BackupPhase): String = ""

    /** What the user reads about an attempt that ended. */
    fun outcome(outcome: BackupOutcome): String = ""

    /** The label of the one recovery action, or null after a verified backup. */
    fun recovery(outcome: BackupOutcome): String? = ""

    /** For an attempt with an unfinished document. [name] is null or blank if the provider gave none. */
    fun unfinished(name: String?): String =
        "The app could not confirm that ${name?.takeUnless(String::isBlank) ?: "the file you chose"} is a complete backup. It does not delete the file. Delete it yourself if you do not need it"

    /** For an attempt whose private files stay. */
    const val FILES_STAY = "A private copy of your data may still be in the app. The next backup tries to delete it"

    const val NOTIFICATION_CHANNEL = "Backups"
    const val NOTIFICATION = "Backup in progress"
}
