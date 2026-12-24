package nz.myinspection.app.verification

import androidx.compose.runtime.mutableStateOf
import java.io.*
import kotlin.test.*
import nz.myinspection.app.feature.settings.retention.PurgeUiState
import nz.myinspection.core.retention.ContactPurgeRejected
import nz.myinspection.core.retention.ContactRetentionState.*

/** T5-CLEAR-CONTACT-FIXTURE: drives the fixture of Retention clear on a fixed clock, without Compose. */
class RetentionVerificationTest {
    /** TestNG runs all tests on one instance of the class, so each test makes its own run. */
    private class Run(run: RetentionRun = RetentionRun(), val reports: MutableList<String> = mutableListOf()) {
        private val saved = mutableStateOf(run)
        val fixture = RetentionFixture(saved) { reports += it }
        fun recreatedFromSavedBytes(): Run {
            val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(saved.value) }.toByteArray()
            return Run(ObjectInputStream(bytes.inputStream()).readObject() as RetentionRun, reports)
        }
    }

    @Test
    fun `a clear of the named tenancy runs, then clears only its row`(): Unit = with(Run()) {
        val before = fixture.rows
        assertEquals(listOf("Sample Tenant-Exampleton and Placeholder Partner-Longname" to PURGEABLE, null to PURGEABLE), before.map { it.tenantName to it.state })
        assertTrue(before.all { it.contactExpiresAtMs!! < FixtureClock.now.toEpochMilli() })
        fixture.start("sample-a", 1_000)
        assertEquals(PurgeUiState.InProgress to before, fixture.purge to fixture.rows)
        fixture.finish()
        assertEquals(null to PURGED, fixture.rows[0].let { it.tenantName to it.state })
        assertEquals(before[1] to PurgeUiState.Idle, fixture.rows[1] to fixture.purge)
        assertEquals(listOf("Clear sample-a started", "Clear sample-a ended"), reports)
    }

    @Test
    fun `a clear of the tenancy without a name runs, then is rejected and changes no row`(): Unit = with(Run()) {
        val before = fixture.rows
        fixture.start("sample-b", 1_000)
        assertEquals<PurgeUiState>(PurgeUiState.InProgress, fixture.purge)
        fixture.finish()
        val restored = recreatedFromSavedBytes().fixture
        assertIs<ContactPurgeRejected.RetentionPeriodNotElapsed>(assertIs<PurgeUiState.Failed>(restored.purge).rejection)
        assertEquals(before, restored.rows)
        assertEquals(listOf("Clear sample-b started", "Clear sample-b ended"), reports)
    }

    @Test
    fun `a recreated fixture waits for the rest of a running clear and ends it once`(): Unit = with(Run()) {
        fixture.start("sample-a", 1_000)
        val second = recreatedFromSavedBytes()
        assertEquals(PurgeUiState.InProgress to 11_000L, second.fixture.purge to second.fixture.remainingMs(5_000))
        repeat(2) { second.fixture.finish() }
        assertNull(second.fixture.remainingMs(5_000))
        assertEquals(listOf("Clear sample-a started", "Clear sample-a ended"), reports)
        assertEquals(PURGED, second.recreatedFromSavedBytes().fixture.rows[0].state)
    }
}
