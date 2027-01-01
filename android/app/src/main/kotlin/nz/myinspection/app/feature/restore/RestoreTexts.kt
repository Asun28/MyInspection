package nz.myinspection.app.feature.restore

import nz.myinspection.core.application.*

/** What the user can do next. A page has one control for it. */
enum class RestoreStep(val label: String) { PASSWORD("Enter the password again"), FILE("Choose another backup"), AGAIN("Try again") }

/** context/DESIGN.md gives this text for an unknown scope, a future format and an unsupported schema. */
private const val UNSUPPORTED = "This backup version or scope is not supported"

/** Why the app did not restore a backup, with its text and the one next step. After each of them the data on this device is as it was.
 *  The app shows English only. A later language takes the place of the texts in this file. */
enum class RestoreProblem(val next: RestoreStep, val text: String) {
    PASSWORD_NOT_ACCEPTED(RestoreStep.PASSWORD, "The app could not open this backup. The password is wrong or the file is damaged"),
    DAMAGED(RestoreStep.FILE, "This backup file is damaged or not complete"),
    NOT_A_FULL_BACKUP(RestoreStep.FILE, "$UNSUPPORTED. It does not hold all app data"),
    NOT_SUPPORTED(RestoreStep.FILE, "$UNSUPPORTED, or the file is not a backup"),
    TOO_MANY_FILES(RestoreStep.FILE, "This backup holds more files than the app can restore"),
    LOW_STORAGE(RestoreStep.AGAIN, "This device does not have enough free space for the restore. Free up space first"),
    SOURCE_UNAVAILABLE(RestoreStep.AGAIN, "Backup provider unavailable"),
    WRITE_FAILED(RestoreStep.AGAIN, "The app could not store the data of the backup on this device"),
    /** The version number of the database is too high for this app. Damage can change that number too. */
    NEWER_APP(RestoreStep.FILE, "$UNSUPPORTED. A newer version of the app may have made it. Update the app or choose another backup"),
    /** The database of the backup is damaged, has another schema or does not fit its photos. The app cannot tell which. */
    DATA_REFUSED(RestoreStep.FILE, "$UNSUPPORTED, or its data did not pass the check"),
    NOT_CHECKED(RestoreStep.AGAIN, "The app could not check the data in this backup. This device may be full"),
    /** Something in the app still wrote when the time was over, so nothing was asked. */
    STILL_WRITING(RestoreStep.AGAIN, "The app is still working on your data, for example on a backup. Wait until that is finished"),
    NOT_ASKED(RestoreStep.AGAIN, "The app could not prepare the restore"),
    UNEXPECTED(RestoreStep.AGAIN, "The restore stopped because of an unexpected error"),
}

/** Each refusal has a problem of the same name. */
fun RestoreRefusal.problem(): RestoreProblem = RestoreProblem.valueOf(name)

/** Null: the app can use the database. */
fun DatabaseCheck.problem(): RestoreProblem? = when (this) {
    is DatabaseCheck.Complete -> null
    DatabaseCheck.NewerApp -> RestoreProblem.NEWER_APP
    DatabaseCheck.Incomplete -> RestoreProblem.DATA_REFUSED
    DatabaseCheck.NotChecked -> RestoreProblem.NOT_CHECKED
}

/** The problem of a request, or null if it can stand. Without an [answer] nothing was asked, because something still wrote. */
fun requestProblem(answer: RestoreRequest?): RestoreProblem? = when (answer) {
    null -> RestoreProblem.STILL_WRITING
    RestoreRequest.STANDS, RestoreRequest.EARLIER_RESTORE -> null
    RestoreRequest.LOW_STORAGE -> RestoreProblem.LOW_STORAGE
    RestoreRequest.NOT_ASKED -> RestoreProblem.NOT_ASKED
}

object RestoreTexts {
    /** The action of the page Backup that opens the page Restore (context/DESIGN.md). */
    const val OPEN = "Restore encrypted backup"
    /** The page Restore, up to a good backup. */
    const val CHOOSE = "Choose a backup"
    const val ENTRY = "Backup password"
    const val CHECK = "Check the backup"
    const val CHECKING = "Checking the backup"
    const val CANCELLING = "Stopping the check"
    const val NO_PICKER = "Android found no app that can open a file"
    /** [name] is null or blank if the provider gave none. */
    fun document(name: String?): String = name?.takeUnless(String::isBlank)?.let { "File: $it" } ?: "The file you chose has no name"
    /** What stands on the page while no backup is open. [problem] is the one of [RestoreForm.problem]. */
    fun closed(problem: RestoreProblem?, filesStay: Boolean): List<String> = listOfNotNull(problem?.text, UNCHANGED.takeIf { problem != null }, FILES_STAY.takeIf { filesStay })

    /** Beside each problem. Never after a request that throws: then nobody knows whether the restore stands. */
    const val UNCHANGED = "Your data on this device is unchanged"
    /** For files of a backup that could not be deleted, after a problem or a cancel. */
    const val FILES_STAY = "Private files of a backup may still be in the app. The app tries to delete them when it starts again"
    /** The same after the end of a restore. Then it can be the old data that stays. */
    const val UNUSED_FILES_STAY = "Private files that the app no longer uses may still be in it. The app tries to delete them when it starts again"
    /** Closes the text about the end of a restore. */
    const val SEEN = "OK"

    /** The heading and the text after the start that ended a restore. Without an [end] the start found no restore. */
    fun end(end: RestoreEnd?): Pair<String, String> = when (end) {
        RestoreEnd.RESTORED -> "Backup restored" to "The app now has the data of the backup. Settings are not in a backup, so they are as before"
        RestoreEnd.NOT_RESTORED -> "Current data restored safely" to "The backup was not restored. The app has the same data as before. You can start the restore again"
        RestoreEnd.LOW_STORAGE -> "Current data restored safely" to "The backup was not restored, because this device did not have enough free space. Free up space, then start the restore again"
        null -> "Nothing was restored" to "The app has the same data as before. You can start the restore again"
    }
}
