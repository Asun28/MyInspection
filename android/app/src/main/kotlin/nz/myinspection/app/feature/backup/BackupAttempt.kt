package nz.myinspection.app.feature.backup

import android.content.Context
import android.content.SharedPreferences
import nz.myinspection.app.export.backup.BackupOutcome

/**
 * One attempt at a backup. The first values are those that a process leaves that ends after it opened the document for writing. The user can put an address or a
 * name into [documentName], so the text form leaves everything out.
 */
data class BackupAttempt(
    val startedAtMs: Long,
    val documentName: String?,
    val outcome: BackupOutcome = BackupOutcome.INTERRUPTED,
    /** Nothing says that the document holds a whole backup. The app does not delete it, so the user must learn its name. */
    val unfinished: Boolean = true,
    /** Private files of the backup can still be in the app. The next backup tries to delete them first. */
    val filesStay: Boolean = true,
) {
    override fun toString(): String = "BackupAttempt"
}

/** The latest attempt, in one private preferences file, so that a new process can show it. Blocking: call it off the main thread. */
class BackupAttemptStore(private val sharedPreferences: SharedPreferences) {
    /** The latest attempt, or null: nothing is stored, it does not decode, or it is verified and unfinished at once. */
    fun read(): BackupAttempt? = try {
        val stored = sharedPreferences.all
        BackupAttempt((stored[STARTED] as String).toLong(), stored[NAME] as String?, BackupOutcome.valueOf(stored[OUTCOME] as String),
            (stored[UNFINISHED] as String).toBooleanStrict(), (stored[FILES_STAY] as String).toBooleanStrict())
            .takeUnless { it.unfinished && it.outcome == BackupOutcome.VERIFIED }
    } catch (_: Exception) {
        null
    }

    /** Replaces the stored attempt in one synchronous commit, and returns its result. */
    fun write(attempt: BackupAttempt): Boolean = sharedPreferences.edit().clear()
        .putString(STARTED, attempt.startedAtMs.toString()).putString(NAME, attempt.documentName)
        .putString(OUTCOME, attempt.outcome.name).putString(UNFINISHED, attempt.unfinished.toString()).putString(FILES_STAY, attempt.filesStay.toString())
        .commit()

    companion object {
        private const val PREFERENCES_NAME = "latest_backup_attempt"
        private const val STARTED = "started_at_ms"
        private const val NAME = "document_name"
        private const val OUTCOME = "outcome"
        private const val UNFINISHED = "unfinished"
        private const val FILES_STAY = "files_stay"

        fun from(context: Context): BackupAttemptStore =
            BackupAttemptStore(context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE))
    }
}
