package nz.myinspection.app.verification

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.io.Serializable
import java.time.Duration
import kotlinx.coroutines.delay
import nz.myinspection.app.feature.settings.retention.*
import nz.myinspection.core.retention.*

/** The whole state of the scenario, which Android keeps when it recreates the Activity. */
internal data class RetentionRun(
    val runningId: String? = null, val endsAtMs: Long? = null, val clearedId: String? = null, val rejected: Boolean = false,
) : Serializable

private const val REJECTED_ID = "sample-b"
private val nowMs = FixtureClock.now.toEpochMilli()
private val endMs = FixtureClock.now.minus(Duration.ofDays(500)).toEpochMilli()
private val rejection = PurgeUiState.Failed(ContactPurgeRejected.RetentionPeriodNotElapsed(REJECTED_ID, contactExpiryMs(endMs), nowMs))

private fun tenancy(id: String, name: String?) = TenancyRetentionStatus(
    id, "sample-property", endMs, contactExpiryMs(endMs), purgedAtMs = null, name, "Sample contact", ContactRetentionState.PURGEABLE,
)
private fun cleared(row: TenancyRetentionStatus) =
    row.copy(purgedAtMs = nowMs, tenantName = null, contact = null, state = ContactRetentionState.PURGED)
private val tenancies = listOf(tenancy("sample-a", "Sample Tenant-Exampleton and Placeholder Partner-Longname"), tenancy(REJECTED_ID, null))

/** Stands for the caller of [RetentionSettingsScreen] on made-up rows. [start] and [finish] only change the saved run and report. */
internal class RetentionFixture(saved: MutableState<RetentionRun>, private val report: (String) -> Unit) {
    private var run by saved

    val rows get() = tenancies.map { if (it.tenancyId == run.clearedId) cleared(it) else it }
    val purge: PurgeUiState get() = if (run.runningId != null) PurgeUiState.InProgress else if (run.rejected) rejection else PurgeUiState.Idle
    fun start(id: String, atMs: Long) {
        run = RetentionRun(runningId = id, endsAtMs = atMs + 15_000, clearedId = run.clearedId)
        report("Clear $id started")
    }

    fun remainingMs(atMs: Long): Long? = run.endsAtMs?.minus(atMs)
    fun finish() {
        val id = run.runningId ?: return
        run = if (id == REJECTED_ID) RetentionRun(clearedId = run.clearedId, rejected = true) else RetentionRun(clearedId = id)
        report("Clear $id ended")
    }
}

/** elapsedRealtime runs on when Android recreates the Activity or its process, so a running clear waits only for its rest. */
internal val retentionScenario = UiVerificationScenario("Retention clear") { report ->
    val saved = rememberSaveable { mutableStateOf(RetentionRun()) }
    val fixture = remember { RetentionFixture(saved, report) }
    LaunchedEffect(saved.value.endsAtMs) { fixture.remainingMs(SystemClock.elapsedRealtime())?.let { delay(it); fixture.finish() } }
    RetentionSettingsScreen(fixture.rows, fixture.purge) { fixture.start(it, SystemClock.elapsedRealtime()) }
}
