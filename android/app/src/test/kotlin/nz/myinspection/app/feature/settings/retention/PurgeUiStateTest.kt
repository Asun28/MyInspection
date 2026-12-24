package nz.myinspection.app.feature.settings.retention

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import nz.myinspection.core.retention.ContactPurgeRejected
import nz.myinspection.core.retention.ContactRetentionState
import nz.myinspection.core.retention.TenancyRetentionStatus

class PurgeUiStateTest {
    private val id = "0198c0de-0000-7000-8000-000000000001"
    private val failed = PurgeUiState.Failed(null)

    private fun row(tenancyId: String, name: String?, state: ContactRetentionState) =
        TenancyRetentionStatus(tenancyId, "property-a", 1, 2, null, name, null, state)

    @Test
    fun `a running clear is busy, and a failure shows its reason only after a confirm in this dialog`() {
        for (match in ConfirmationState.entries) for (confirmed in listOf(false, true)) {
            val matched = match == ConfirmationState.MATCHED
            assertEquals(ClearDialogUi(true, false, "Clearing contact info"), clearDialogUi(PurgeUiState.InProgress, match, confirmed))
            assertEquals(ClearDialogUi(false, matched, null), clearDialogUi(PurgeUiState.Idle, match, confirmed))
            val reason = if (confirmed) "Contact info was not cleared. Try again." else null
            assertEquals(ClearDialogUi(false, matched, reason), clearDialogUi(failed, match, confirmed))
        }
    }

    @Test
    fun `each rejection has its own text without the tenancy id, and the dialog shows it`() {
        val rejections = listOf(
            ContactPurgeRejected.TenancyNotFound(id), ContactPurgeRejected.TenancyNotEnded(id),
            ContactPurgeRejected.RetentionPeriodNotElapsed(id, 2, 1), ContactPurgeRejected.AlreadyPurged(id, 1),
        )
        val texts = rejections.map { clearDialogUi(PurgeUiState.Failed(it), ConfirmationState.MATCHED, confirmed = true).message }
        assertEquals(rejections.map(::purgeFailureText), texts)
        assertEquals(5, (texts + purgeFailureText(null)).toSet().size, "$texts")
        assertFalse(texts.any { id in it.orEmpty() }, "$texts")
    }

    @Test
    fun `a cleared or missing row closes the dialog only in Idle`() {
        fun titles(purge: PurgeUiState) = (ContactRetentionState.entries + null).associateWith { state ->
            val rows = listOfNotNull(row("other", "Other Tenant", ContactRetentionState.PURGEABLE), state?.let { row(id, "Sample Tenant", it) })
            openClearDialog(id, rows, purge)
        }
        val open = ContactRetentionState.entries.associateWith<ContactRetentionState?, String?> { "Sample Tenant" }
        assertEquals(open + mapOf(ContactRetentionState.PURGED to null, null to null), titles(PurgeUiState.Idle))
        for (purge in listOf(PurgeUiState.InProgress, failed)) assertEquals(open + (null to "Tenancy 0198c0de"), titles(purge))
        for (purge in listOf(PurgeUiState.Idle, PurgeUiState.InProgress, failed)) assertEquals(null, openClearDialog(null, listOf(row(id, null, ContactRetentionState.PURGEABLE)), purge))
    }
}
