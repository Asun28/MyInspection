package nz.myinspection.core.notice

import nz.myinspection.core.compliance.ComplianceReasonKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NoticeReasonText(
    val english: String,
    val chinese: String,
)

data class NoticeStatusText(
    val label: String,
    val isError: Boolean,
)

fun recordedNoticeStatus(isCompliant: Boolean): NoticeStatusText = if (isCompliant) {
    NoticeStatusText(label = "✓ Delivery recorded", isError = false)
} else {
    NoticeStatusText(label = "⚠ Delivery recorded — notice period failed", isError = true)
}

/** Fixed user-facing correction copy for the compliance engine's stable reason keys. */
fun noticeReasonText(key: ComplianceReasonKey): NoticeReasonText = when (key) {
    ComplianceReasonKey.UNKNOWN_ENTRY_PURPOSE -> NoticeReasonText(
        english = "This visit type cannot be checked. Choose an inspection entry.",
        chinese = "无法核验此到访类型。请选择巡检项目。",
    )
    ComplianceReasonKey.UNKNOWN_INSPECTION_TYPE -> NoticeReasonText(
        english = "This inspection type cannot be checked. Choose a supported inspection type.",
        chinese = "无法核验此巡检类型。请选择受支持的巡检类型。",
    )
    ComplianceReasonKey.INVALID_PROPERTY_ID -> NoticeReasonText(
        english = "The property cannot be checked. Choose the property again.",
        chinese = "无法核验该物业。请重新选择物业。",
    )
    ComplianceReasonKey.INVALID_HISTORY_ENTRY -> NoticeReasonText(
        english = "A previous inspection record cannot be checked. Review the schedule history.",
        chinese = "无法核验一条既往巡检记录。请检查巡检日程记录。",
    )
    ComplianceReasonKey.NOTICE_TOO_SHORT -> NoticeReasonText(
        english = "The required notice period has not been met. Choose a later inspection time.",
        chinese = "尚未满足规定的通知期限。请选择更晚的巡检时间。",
    )
    ComplianceReasonKey.NOTICE_TOO_EARLY -> NoticeReasonText(
        english = "The inspection is beyond the allowed notice window. Choose an earlier inspection date.",
        chinese = "巡检日期超出允许的通知期限。请选择更早的巡检日期。",
    )
    ComplianceReasonKey.OUTSIDE_VISIT_WINDOW -> NoticeReasonText(
        english = "The inspection is outside the permitted visiting hours. Choose another time.",
        chinese = "巡检时间不在允许的到访时段内。请选择其他时间。",
    )
    ComplianceReasonKey.FREQUENCY_LIMIT -> NoticeReasonText(
        english = "This inspection is too close to another recorded inspection. Choose a date outside the minimum interval.",
        chinese = "本次巡检与另一条已记录巡检相隔过近。请选择符合最短间隔要求的日期。",
    )
}

/** Fixed copy of the refused scheduled time of a block, in [zone]; every block has one. */
fun noticeEnteredTimeText(blocked: NoticeGeneration.Blocked, zone: ZoneId): NoticeReasonText {
    val entered = blocked.requestedAt.atZone(zone)
    return NoticeReasonText(
        english = "Entered inspection time: ${ENGLISH_TIME.format(entered)}.",
        chinese = "已填巡检时间：${CHINESE_TIME.format(entered)}。",
    )
}

/** Fixed copy of the suggested date of a block, in [zone], without the entered time; null without a suggestion. */
fun noticeSuggestionText(blocked: NoticeGeneration.Blocked, zone: ZoneId): NoticeReasonText? {
    val suggested = blocked.suggestedAt?.atZone(zone) ?: return null
    return NoticeReasonText(
        english = "First available date at the same time in the next $NOTICE_SUGGESTION_DAYS days: ${ENGLISH_TIME.format(suggested)}.",
        chinese = "未来 $NOTICE_SUGGESTION_DAYS 天同一时刻的首个可选日期：${CHINESE_TIME.format(suggested)}。",
    )
}

/**
 * The delivery time picked in [zone]. A local time that daylight saving skips moves later by the gap; a repeated one is
 * the first of the two.
 */
fun deliveryInstant(date: LocalDate, hour: Int, minute: Int, zone: ZoneId): Instant =
    date.atTime(hour, minute).atZone(zone).toInstant()

/** Fixed copy of a delivery time, in [zone]. */
fun deliveryTimeText(deliveredAt: Instant, zone: ZoneId): String = ENGLISH_TIME.format(deliveredAt.atZone(zone))

private val ENGLISH_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.ENGLISH)
private val CHINESE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu'年'M'月'd'日' HH:mm", Locale.ENGLISH)
