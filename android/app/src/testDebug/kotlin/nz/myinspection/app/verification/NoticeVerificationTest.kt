package nz.myinspection.app.verification

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import nz.myinspection.app.feature.notice.NoticeCorrectionUi
import nz.myinspection.app.feature.notice.NoticeUiStatus
import nz.myinspection.app.feature.notice.earlierDeliveryTexts
import nz.myinspection.app.feature.notice.recordedDeliveryText
import nz.myinspection.core.compliance.ComplianceReasonKey.NOTICE_TOO_SHORT
import nz.myinspection.core.compliance.ComplianceReasonKey.OUTSIDE_VISIT_WINDOW
import nz.myinspection.core.notice.NoticeDeliveryMethod

/** Reads each Notice fixture state and action of the verification host as card 6 reads them on the emulator, without Compose. */
class NoticeVerificationTest {
    private val blocked = noticeStates.getValue("Notice blocked")
    private val entered = "Entered inspection time: 23 Dec 2026, 16:00."
    private val suggestion = "First available date at the same time in the next 7 days: 24 Dec 2026, 16:00."

    @Test
    fun `the host index ends with the four Notice scenarios`() {
        val names = listOf("Notice blocked", "Notice two reasons", "Notice valid", "Notice recorded")
        assertEquals(names, scenarios.takeLast(4).map { it.name })
    }

    @Test
    fun `Notice blocked has short notice only, the entered time and a suggestion one day later`() {
        assertEquals(NoticeUiStatus.BLOCKED, blocked.status)
        assertEquals(listOf(NOTICE_TOO_SHORT), blocked.reasonKeys)
        assertEquals(entered, blocked.enteredTime?.english)
        assertEquals(suggestion, blocked.suggestion?.english)
    }

    @Test
    fun `Notice two reasons has both reasons, its entered time and no suggestion`() {
        val state = noticeStates.getValue("Notice two reasons")
        assertEquals(NoticeUiStatus.BLOCKED, state.status)
        assertEquals(listOf(NOTICE_TOO_SHORT, OUTSIDE_VISIT_WINDOW), state.reasonKeys)
        assertEquals("Entered inspection time: 23 Dec 2026, 20:00.", state.enteredTime?.english)
        assertNull(state.suggestion)
    }

    @Test
    fun `Notice valid passes, Notice recorded fails, and both carry the copy of Notice blocked`() {
        val valid = noticeStates.getValue("Notice valid")
        val recorded = noticeStates.getValue("Notice recorded")
        assertEquals(NoticeUiStatus.VALID to true, valid.status to valid.validationPassed)
        assertEquals(NoticeUiStatus.RECORDED to false, recorded.status to recorded.validationPassed)
        assertEquals(NoticeDeliveryMethod.EMAIL to FixtureClock.now, recorded.deliveryMethod to recorded.deliveryTime)
        assertEquals("Delivery: Email, 22 Dec 2026, 10:00", recordedDeliveryText(recorded, FixtureClock.zone))
        listOf(valid, recorded).forEach {
            assertEquals(entered, it.enteredTime?.english)
            assertEquals(suggestion, it.suggestion?.english)
        }
    }

    @Test
    fun `Notice copied shows the delivery form with no method and no time`() {
        val copied = noticeStates.getValue("Notice copied")
        assertEquals(NoticeUiStatus.COPIED to true, copied.status to copied.shareBoundaryAcknowledged)
        assertNull(copied.deliveryMethod)
        assertNull(copied.deliveryTime)
    }

    @Test
    fun `Notice corrected passes and keeps the failed first record`() {
        val corrected = noticeStates.getValue("Notice corrected")
        assertEquals(NoticeUiStatus.RECORDED to true, corrected.status to corrected.validationPassed)
        assertEquals("Delivery: Letter, 21 Dec 2026, 14:00", recordedDeliveryText(corrected, FixtureClock.zone))
        val earlier = "Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail. Corrected: 22 Dec 2026, 10:00."
        assertEquals(listOf(earlier), earlierDeliveryTexts(corrected, FixtureClock.zone))
    }

    @Test
    fun `Notice correcting is Notice recorded with another method in the open form`() {
        val recorded = noticeStates.getValue("Notice recorded")
        val correction = NoticeCorrectionUi(NoticeDeliveryMethod.LETTER, FixtureClock.now)
        assertEquals(recorded.copy(correction = correction), noticeStates.getValue("Notice correcting"))
    }

    @Test
    fun `each action only reports its name, the delivery time adds its value, and Copy returns no notice`() {
        val reports = mutableListOf<String>()
        val actions = noticeActions { reports += it }
        actions.onCorrectSchedule()
        assertNull(actions.onCopy())
        actions.onDeliveryTimeChange(FixtureClock.now)
        actions.onRecordDelivery(NoticeDeliveryMethod.EMAIL, FixtureClock.now)
        actions.onDone()
        actions.onCorrectDelivery()
        actions.onCancelCorrection()
        actions.onSaveCorrection(NoticeDeliveryMethod.LETTER, FixtureClock.now)
        val time = "Delivery time 2026-12-21T21:00:00Z"
        val correction = listOf("Correct delivery", "Cancel", "Save correction LETTER 2026-12-21T21:00:00Z")
        assertEquals(listOf("Review inspection time", "Copy notice", time, "Record delivery", "Done") + correction, reports)
    }
}
