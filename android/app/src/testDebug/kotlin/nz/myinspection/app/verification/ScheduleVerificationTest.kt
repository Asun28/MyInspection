package nz.myinspection.app.verification

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import nz.myinspection.app.feature.schedule.ScheduleBadge
import nz.myinspection.app.feature.schedule.ScheduleEvent
import nz.myinspection.app.feature.schedule.SchedulePermissionState
import nz.myinspection.app.feature.schedule.SchedulePresentation
import nz.myinspection.app.feature.schedule.ScheduleRow
import nz.myinspection.app.feature.schedule.ScheduleScreenState
import nz.myinspection.app.feature.schedule.ScheduleUiState

/** Drives each Schedule fixture of the verification host as card 5 drives it on the emulator, without Compose. */
class ScheduleVerificationTest {
    private class Run(name: String) {
        val reports = mutableListOf<String>()
        var state: ScheduleUiState? = null
        val fixture = scheduleFixtures.getValue(name)({ reports += it }, { state = it }).also { it.start() }
        val rows: List<ScheduleRow> get() = (state?.screen as ScheduleScreenState.Content).rows
    }

    @Test
    fun `the host index lists the four Schedule scenarios right after Host check`() {
        val names = listOf("Host check", "Schedule list", "Schedule empty", "Schedule permission", "Schedule retry")
        assertEquals(names, scenarios.take(5).map { it.name })
    }

    @Test
    fun `the list scenario shows three made-up rows and each tap routes`() {
        val run = Run("Schedule list")
        assertEquals(listOf(ScheduleBadge.DUE, ScheduleBadge.FIRST_INSPECTION, ScheduleBadge.NONE), run.rows.map { it.badge })
        assertEquals(Instant.parse("2026-12-26T21:00:00Z"), run.rows[0].dueAt)
        run.rows.drop(1).forEach { run.fixture.event(ScheduleEvent.RowActivated(it.propertyId, it.inspectionType)) }
        assertEquals(listOf("Route sample-b ANNUAL", "Route sample-c INGOING"), run.reports)
    }

    @Test
    fun `the empty scenario publishes no content`() {
        assertEquals(ScheduleScreenState.NoContentEmpty, Run("Schedule empty").state?.screen)
    }

    @Test
    fun `the permission scenario shows the blocked banner beside the rows and opens settings`() {
        val run = Run("Schedule permission")
        assertEquals(SchedulePermissionState.BLOCKED, run.state?.permission)
        assertNotNull(SchedulePresentation.feedbackBannerOf(run.state!!))
        assertEquals(3, run.rows.size)
        run.fixture.openSettings()
        assertEquals(listOf("Notification settings"), run.reports)
    }

    @Test
    fun `the retry scenario fails twice, keeps the rows and clears the banner on the third attempt`() {
        val run = Run("Schedule retry")
        repeat(2) {
            assertNotNull(SchedulePresentation.failureBannerOf(run.state!!))
            assertEquals(3, run.rows.size)
            run.fixture.retry()
        }
        assertNull(SchedulePresentation.failureBannerOf(run.state!!))
        assertEquals(listOf("Registration 1 failed", "Registration 2 failed", "Registration 3 admitted"), run.reports)
    }
}
