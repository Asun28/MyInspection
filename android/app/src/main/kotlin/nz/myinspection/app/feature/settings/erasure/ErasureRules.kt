package nz.myinspection.app.feature.settings.erasure

import nz.myinspection.app.feature.settings.retention.ConfirmationState

/** The word that the user types before the app deletes all its data (context/DESIGN.md). */
const val ERASE_TOKEN = "ERASE"

/** The texts of the page `Delete all local data`, in one place for a later second language. */
object ErasureTexts {
    /** What the deletion removes: plans/local-data-erasure.md holds the place of each one. */
    val removed = listOf(
        "Properties, tenancies, inspections, notices and the schedule",
        "Photos and audio stored in MyInspection",
        "Reports that MyInspection keeps on this device",
        "Settings, reminders and MyInspection's record of your backups. The backup files are not part of this.",
        "Any password or key saved in MyInspection",
        "Temporary files in MyInspection from imports, backups and restores",
        "Everything in the folders Android/media/nz.myinspection.app and Android/data/nz.myinspection.app, also on a memory card. " +
            "This includes a backup saved there. Move it out first.",
    )
    val kept = listOf(
        "Encrypted backups you saved outside MyInspection will not be deleted.",
        "Other files outside MyInspection will not be deleted: reports you saved or sent, and original photos and documents you imported.",
        "A notice you copied can stay on the clipboard and in the clipboard history of your keyboard. MyInspection does not clear them.",
    )
    const val NO_BACKUP = "No verified backup yet. Without a backup, nobody can bring your records back."
    const val CHECK_BACKUP = "Check that you still have the backup file and its password. There is no password recovery."
    const val BACKUP_LIMITS = "A backup holds only the records and photos that were in MyInspection when you made it. " +
        "It does not hold your settings or report PDFs, so it cannot bring them back."
    const val NO_UNDO = "You cannot undo this."
    const val INSTRUCTION = "Type $ERASE_TOKEN to confirm."
    const val MISMATCH = "The text does not match. Type $ERASE_TOKEN in capital letters."
    const val BACKUP_RUNNING = "A backup is running. Wait until it ends."
    const val ERASING = "Deleting all local data. MyInspection will close."
    const val NOT_STARTED = "Nothing was deleted, because the deletion could not start. Try again."
}

/** Where the page stands. [ERASING] ends with the app, or with [NOT_STARTED] when nothing was deleted. */
enum class ErasureStep { REVIEW, ERASING, NOT_STARTED }

/** [canLeave] is false while the deletion runs: Back and the other actions do nothing then. */
data class ErasureUi(val canLeave: Boolean, val canErase: Boolean, val message: String?)

/** The lines of the page about the last verified backup. [lastBackup] is its line on the Backup page, or null without one. */
fun backupLines(lastBackup: String?): List<String> =
    (if (lastBackup == null) listOf(ErasureTexts.NO_BACKUP) else listOf(lastBackup, ErasureTexts.CHECK_BACKUP)) + ErasureTexts.BACKUP_LIMITS

/** What the page allows and says. */
fun erasureUi(step: ErasureStep, match: ConfirmationState, backupRunning: Boolean): ErasureUi =
    if (step == ErasureStep.ERASING) ErasureUi(canLeave = false, canErase = false, ErasureTexts.ERASING)
    else ErasureUi(
        canLeave = true,
        canErase = match == ConfirmationState.MATCHED && !backupRunning,
        message = when {
            backupRunning -> ErasureTexts.BACKUP_RUNNING
            match == ConfirmationState.MISMATCH -> ErasureTexts.MISMATCH
            step == ErasureStep.NOT_STARTED -> ErasureTexts.NOT_STARTED
            else -> null
        },
    )
