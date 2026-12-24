package nz.myinspection.app.feature.settings.erasure

import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.app.feature.settings.retention.ConfirmationState.EMPTY
import nz.myinspection.app.feature.settings.retention.ConfirmationState.MATCHED
import nz.myinspection.app.feature.settings.retention.ConfirmationState.MISMATCH
import nz.myinspection.app.feature.settings.retention.confirmationState

class ErasureRulesTest {
    @Test
    fun `before the deletion, only the exact word without a running backup allows it, and the user can leave`() {
        for (step in listOf(ErasureStep.REVIEW, ErasureStep.NOT_STARTED)) {
            val idle = if (step == ErasureStep.REVIEW) null else "Nothing was deleted, because the deletion could not start. Try again."
            val backup = "A backup is running. Wait until it ends."
            assertEquals(ErasureUi(canLeave = true, canErase = true, idle), erasureUi(step, confirmationState("ERASE", ERASE_TOKEN), false))
            assertEquals(ErasureUi(canLeave = true, canErase = false, idle), erasureUi(step, EMPTY, false))
            assertEquals(ErasureUi(canLeave = true, canErase = false, "The text does not match. Type ERASE in capital letters."),
                erasureUi(step, confirmationState("erase", ERASE_TOKEN), false))
            for (match in listOf(EMPTY, MISMATCH, MATCHED)) assertEquals(ErasureUi(canLeave = true, canErase = false, backup), erasureUi(step, match, true))
        }
    }

    @Test
    fun `while the deletion runs, nobody can leave or start a second one`() {
        for (match in listOf(EMPTY, MISMATCH, MATCHED)) for (backup in listOf(true, false))
            assertEquals(ErasureUi(canLeave = false, canErase = false, "Deleting all local data. MyInspection will close."), erasureUi(ErasureStep.ERASING, match, backup))
    }

    @Test
    fun `the page says what stays, where a backup does not stay, and what no backup brings back`() {
        assertEquals("Encrypted backups you saved outside MyInspection will not be deleted.", ErasureTexts.kept.first())
        assertEquals("Everything in the folders Android/media/nz.myinspection.app and Android/data/nz.myinspection.app, also on a memory card. " +
            "This includes a backup saved there. Move it out first.", ErasureTexts.removed.last())
        val limits = "A backup holds only the records and photos that were in MyInspection when you made it. " +
            "It does not hold your settings or report PDFs, so it cannot bring them back."
        assertEquals(listOf("No verified backup yet. Without a backup, nobody can bring your records back.", limits), backupLines(null))
        assertEquals(listOf("1 December", "Check that you still have the backup file and its password. There is no password recovery.", limits), backupLines("1 December"))
    }
}
