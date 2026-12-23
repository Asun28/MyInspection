package nz.myinspection.app.feature.settings.retention

import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.app.feature.settings.retention.ConfirmationState.*
import nz.myinspection.core.retention.ContactRetentionState
import nz.myinspection.core.retention.TenancyRetentionStatus

class ClearContactConfirmationTest {
    @Test
    fun `only the exact word matches, and spaces around it are ignored`() {
        val expected = mapOf(
            "" to EMPTY, "  " to EMPTY, "CLEAR" to MATCHED, "CLEAR " to MATCHED, " CLEAR" to MATCHED, " CLEAR " to MATCHED,
            "CLEA" to MISMATCH, "clear" to MISMATCH, "Clear" to MISMATCH, "CL EAR" to MISMATCH, "CLEAR all" to MISMATCH, "Sample Tenant" to MISMATCH,
        )
        assertEquals(expected, expected.mapValues { (typed, _) -> confirmationState(typed, CLEAR_CONTACT_TOKEN) })
    }

    @Test
    fun `only a mismatch shows the one fixed line`() {
        val line = "The text does not match. Type CLEAR in capital letters."
        assertEquals(mapOf(EMPTY to null, MISMATCH to line, MATCHED to null), ConfirmationState.entries.associateWith(::mismatchText))
    }

    @Test
    fun `the label is the tenant name, or a short tenancy id when the name is missing or blank`() {
        val labels = listOf("Sample Tenant", null, " ").map { name ->
            tenancyLabel(TenancyRetentionStatus("0198c0de-0000-7000-8000-000000000001", "property-a", 1, 2, null, name, null, ContactRetentionState.PURGEABLE))
        }
        assertEquals(listOf("Sample Tenant", "Tenancy 0198c0de", "Tenancy 0198c0de"), labels)
    }
}
