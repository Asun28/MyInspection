package nz.myinspection.app.verification

import androidx.compose.runtime.mutableStateOf
import java.io.*
import kotlin.test.*
import nz.myinspection.app.feature.settings.retention.PurgeUiState
import nz.myinspection.core.retention.ContactPurgeRejected
import nz.myinspection.core.retention.ContactRetentionState.*

/** T5-CLEAR-CONTACT-FIXTURE: drives the fixture of Retention clear on a fixed clock, without Compose. */
class RetentionVerificationTest {
    private val reports = mutableListOf<String>()
    private var saved = mutableStateOf(RetentionRun())
    private var fixture = RetentionFixture(saved) { reports += it }

    private fun recreateFromSavedBytes() {
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(saved.value) }.toByteArray()
        saved = mutableStateOf(ObjectInputStream(bytes.inputStream()).readObject() as RetentionRun)
        fixture = RetentionFixture(saved) { reports += it }
    }

    @Test
    fun `a clear of the named tenancy runs, then clears only its row`() {
        val before = fixture.rows
        assertEquals(listOf("Sample Tenant" to PURGEABLE, null to PURGEABLE), before.map { it.tenantName to it.state })
        assertTrue(before.all { it.contactExpiresAtMs!! < FixtureClock.now.toEpochMilli() })
        fixture.start("sample-a", 1_000)
        assertEquals(PurgeUiState.InProgress to before, fixture.purge to fixture.rows)
        fixture.finish()
        assertEquals(null to PURGED, fixture.rows[0].let { it.tenantName to it.state })
        assertEquals(before[1] to PurgeUiState.Idle, fixture.rows[1] to fixture.purge)
        assertEquals(listOf("Clear sample-a started", "Clear sample-a ended"), reports)
    }

    @Test
    fun `a clear of the tenancy without a name runs, then is rejected and changes no row`() {
        val before = fixture.rows
        fixture.start("sample-b", 1_000)
        assertEquals<PurgeUiState>(PurgeUiState.InProgress, fixture.purge)
        fixture.finish()
        recreateFromSavedBytes()
        assertIs<ContactPurgeRejected.RetentionPeriodNotElapsed>(assertIs<PurgeUiState.Failed>(fixture.purge).rejection)
        assertEquals(before, fixture.rows)
        assertEquals(listOf("Clear sample-b started", "Clear sample-b ended"), reports)
    }

    @Test
    fun `a recreated fixture waits for the rest of a running clear and ends it once`() {
        fixture.start("sample-a", 1_000)
        recreateFromSavedBytes()
        assertEquals(PurgeUiState.InProgress to 11_000L, fixture.purge to fixture.remainingMs(5_000))
        repeat(2) { fixture.finish() }
        assertNull(fixture.remainingMs(5_000))
        assertEquals(listOf("Clear sample-a started", "Clear sample-a ended"), reports)
        recreateFromSavedBytes()
        assertEquals(PURGED, fixture.rows[0].state)
    }
}
