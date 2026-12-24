package nz.myinspection.app.verification

import java.time.Clock
import java.time.Duration
import nz.myinspection.app.feature.notice.NoticeCenterScreen
import nz.myinspection.app.feature.notice.NoticeComposeActions
import nz.myinspection.app.feature.notice.NoticeComposeScreen
import nz.myinspection.app.feature.notice.NoticeComposeUi
import nz.myinspection.app.feature.notice.NoticeCorrectionUi
import nz.myinspection.app.feature.notice.NoticeUiStatus
import nz.myinspection.core.compliance.ComplianceReasonKey
import nz.myinspection.core.notice.NoticeDeliveryMethod
import nz.myinspection.core.notice.NoticeEarlierDelivery
import nz.myinspection.core.notice.NoticeGeneration
import nz.myinspection.core.notice.noticeEnteredTimeText
import nz.myinspection.core.notice.noticeSuggestionText

/** Short notice only: entered 30 hours after the fixture instant, with a suggestion one day later. */
private val shortNotice = FixtureClock.now.plus(Duration.ofHours(30)).let {
    NoticeGeneration.Blocked(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), it, it.plus(Duration.ofDays(1)))
}

/** Two reasons, so NoticeService gives no suggestion: entered 34 hours after the fixture instant. */
private val twoReasons = NoticeGeneration.Blocked(
    listOf(ComplianceReasonKey.NOTICE_TOO_SHORT, ComplianceReasonKey.OUTSIDE_VISIT_WINDOW),
    FixtureClock.now.plus(Duration.ofHours(34)),
    null,
)

/**
 * One fixed state on made-up names. Every state carries the entered time and the suggestion of its block, whatever the
 * status, so that the screen must hide both outside BLOCKED. A failed state carries the reasons of its block.
 */
private fun noticeState(status: NoticeUiStatus, block: NoticeGeneration.Blocked, passed: Boolean) = NoticeComposeUi(
    status = status,
    recipientName = "Sample Tenant",
    senderName = "Example Landlord",
    fullText = if (status == NoticeUiStatus.BLOCKED) "" else "Sample notice of inspection for 1 Sample Lane.",
    reasonKeys = if (passed) emptyList() else block.reasonKeys,
    enteredTime = noticeEnteredTimeText(block, FixtureClock.zone),
    suggestion = noticeSuggestionText(block, FixtureClock.zone),
    validationPassed = passed,
)

/** Each Notice scenario by name, in index order. */
internal val noticeStates: Map<String, NoticeComposeUi> = linkedMapOf(
    "Notice copied" to
        noticeState(NoticeUiStatus.COPIED, shortNotice, passed = true).copy(shareBoundaryAcknowledged = true),
    // The first record failed its compliance check, and the corrected one passed.
    "Notice corrected" to noticeState(NoticeUiStatus.RECORDED, shortNotice, passed = true).copy(
        deliveryMethod = NoticeDeliveryMethod.LETTER,
        deliveryTime = FixtureClock.now.minus(Duration.ofHours(20)),
        earlierDeliveries = listOf(
            NoticeEarlierDelivery(NoticeDeliveryMethod.SMS, FixtureClock.now.minus(Duration.ofHours(1)), false, FixtureClock.now),
        ),
    ),
    "Notice correcting" to noticeState(NoticeUiStatus.RECORDED, shortNotice, passed = false).copy(
        deliveryMethod = NoticeDeliveryMethod.EMAIL,
        deliveryTime = FixtureClock.now,
        correction = NoticeCorrectionUi(NoticeDeliveryMethod.LETTER, FixtureClock.now),
    ),
    "Notice blocked" to noticeState(NoticeUiStatus.BLOCKED, shortNotice, passed = false),
    "Notice two reasons" to noticeState(NoticeUiStatus.BLOCKED, twoReasons, passed = false),
    "Notice valid" to noticeState(NoticeUiStatus.VALID, shortNotice, passed = true),
    "Notice recorded" to noticeState(NoticeUiStatus.RECORDED, shortNotice, passed = false)
        .copy(deliveryMethod = NoticeDeliveryMethod.EMAIL, deliveryTime = FixtureClock.now),
)

/** Every action only reports its name. Copy returns no notice, so the screen writes no clipboard. */
internal fun noticeActions(report: (String) -> Unit) = NoticeComposeActions(
    onRecipientNameChange = { report("Recipient name") },
    onSenderNameChange = { report("Sender name") },
    onGenerate = { report("Check and generate") },
    onAcknowledgeShareBoundary = { report("I understand") },
    onCopy = { report("Copy notice"); null },
    onCopied = { report("Copied") },
    onDeliveryMethodChange = { report("Delivery method $it") },
    onDeliveryTimeChange = { report("Delivery time $it") },
    onRecordDelivery = { _, _ -> report("Record delivery") },
    onCorrectSchedule = { report("Review inspection time") },
    onDone = { report("Done") },
    onCorrectDelivery = { report("Correct delivery") },
    onCancelCorrection = { report("Cancel") },
    onSaveCorrection = { method, time -> report("Save correction $method $time") },
)

private val noticeCenter = UiVerificationScenario("Notice center") { report ->
    NoticeCenterScreen(emptyList(), onNewNotice = { report("New notice") }, onOpenNotice = { report("Open notice") })
}

internal val noticeScenarios = listOf(noticeCenter) + noticeStates.map { (name, state) ->
    UiVerificationScenario(name) { NoticeComposeScreen(state, noticeActions(it), Clock.fixed(FixtureClock.now, FixtureClock.zone)) }
}
