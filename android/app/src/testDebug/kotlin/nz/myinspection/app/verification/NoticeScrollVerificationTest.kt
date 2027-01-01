package nz.myinspection.app.verification

import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.app.feature.notice.NoticeUiStatus
import nz.myinspection.core.compliance.ComplianceReasonKey

/** T2-NOTICE-SCROLL-FIXTURE: Notice scroll is Notice recorded with all eight reasons, listed before the other Notice scenarios. */
class NoticeScrollVerificationTest {
    @Test
    fun `the host index puts Notice scroll between the Schedule scenarios and the four Notice scenarios`() {
        val schedule = listOf("Host check", "Schedule list", "Schedule empty", "Schedule permission", "Schedule retry", "Schedule no retry")
        val form = listOf("Retention clear", "Camera message", "Notice scroll", "Notice center", "Notice copied", "Notice corrected", "Notice correcting")
        val notice = listOf("Notice blocked", "Notice two reasons", "Notice valid", "Notice recorded")
        assertEquals(schedule + form + notice, scenarios.map { it.name })
    }

    @Test
    fun `Notice scroll is Notice recorded with each reason key once`() {
        val recorded = noticeStates.getValue("Notice recorded")
        assertEquals(NoticeUiStatus.RECORDED to false, noticeScrollState.status to noticeScrollState.validationPassed)
        assertEquals(8, noticeScrollState.reasonKeys.size)
        assertEquals(ComplianceReasonKey.entries.toSet(), noticeScrollState.reasonKeys.toSet())
        assertEquals(recorded.copy(reasonKeys = noticeScrollState.reasonKeys), noticeScrollState)
    }
}
