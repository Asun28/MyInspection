package nz.myinspection.app.verification

import nz.myinspection.app.feature.notice.NoticeComposeScreen
import nz.myinspection.core.compliance.ComplianceReasonKey

/**
 * Notice recorded with each reason key once, so the screen is taller than the Pixel_6 viewport at font scale 1 and
 * Review inspection time starts below it. RECORDED focuses the status banner at the top, so nothing scrolls on open.
 */
internal val noticeScrollState = noticeStates.getValue("Notice recorded")
    .copy(reasonKeys = ComplianceReasonKey.entries.toList())

internal val noticeScrollScenario = UiVerificationScenario("Notice scroll") {
    NoticeComposeScreen(noticeScrollState, noticeActions(it))
}
