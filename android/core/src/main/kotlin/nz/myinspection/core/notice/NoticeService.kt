package nz.myinspection.core.notice

import nz.myinspection.core.compliance.ComplianceEngine
import nz.myinspection.core.compliance.ComplianceReasonKey
import nz.myinspection.core.compliance.ExistingScheduledEntry
import nz.myinspection.core.compliance.ScheduleRequest
import nz.myinspection.core.compliance.ScheduleValidation
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Notice as NoticeRow
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Collections
import java.util.Locale

data class NoticeComposeRequest(
    val inspectionId: String,
    val recipientName: String,
    val senderName: String,
)

enum class NoticeDeliveryMethod {
    SMS,
    EMAIL,
    LETTER,
}

data class NoticeRecord(
    val id: String,
    val inspectionId: String,
    val fullText: String,
    val generatedAt: Instant,
    val scheduledAt: Instant,
    val deliveryMethod: NoticeDeliveryMethod?,
    val deliveredAt: Instant?,
    val leadHours: Long,
    val validationSnapshot: String,
    /** Each delivery that a correction replaced, newest first. The delivery fields above hold the current one. */
    val earlierDeliveries: List<NoticeEarlierDelivery> = emptyList(),
)

/** A recorded delivery that a correction replaced at [correctedAt]. */
data class NoticeEarlierDelivery(
    val method: NoticeDeliveryMethod, val deliveredAt: Instant, val isCompliant: Boolean, val correctedAt: Instant,
)

data class NoticeCopy(
    val fullText: String,
    /** Safe for an ambient/lock-screen confirmation; the actual clipboard still receives [fullText]. */
    val lockScreenText: String = "Inspection notice ready to copy",
    /** Android clipboard adapters use this to suppress sensitive preview content. */
    val isSensitive: Boolean = true,
)

sealed interface NoticeGeneration {
    data class Created(val notice: NoticeRecord) : NoticeGeneration

    /** [requestedAt] is the refused scheduled time; [suggestedAt] is null unless short notice is the only reason. */
    data class Blocked(val reasonKeys: List<ComplianceReasonKey>, val requestedAt: Instant, val suggestedAt: Instant?) : NoticeGeneration
}

internal const val NOTICE_SUGGESTION_DAYS = 7L

sealed interface NoticeDeliveryResult {
    data class Recorded(
        val notice: NoticeRecord,
        val isCompliant: Boolean,
        val reasonKeys: List<ComplianceReasonKey>,
    ) : NoticeDeliveryResult

    data class AlreadyRecorded(val notice: NoticeRecord) : NoticeDeliveryResult

    data class Rejected(val reason: NoticeDeliveryTimeReason) : NoticeDeliveryResult
}

enum class NoticeDeliveryTimeReason {
    BEFORE_GENERATION,
    FUTURE,
}

/**
 * Generates and records inspection notices. The app only copies the returned text; it has no sending operation.
 */
class NoticeService(
    private val database: MyInspectionDatabase,
    private val compliance: ComplianceEngine,
    private val uuid: Uuid7Generator = Uuid7Generator(),
    private val clock: ClockMs = SystemClockMs,
    private val zone: ZoneId = ZoneId.of("Pacific/Auckland"),
) {
    fun generate(request: NoticeComposeRequest): NoticeGeneration = database.transactionWithResult {
        require(request.recipientName.isNotBlank()) { "recipientName must not be blank" }
        require(request.senderName.isNotBlank()) { "senderName must not be blank" }

        val context = loadContext(request.inspectionId, activeOnly = true)
        val generatedAtMs = clock.nowMs()
        val validation = compliance.validateSchedule(
            context.scheduleRequest(Instant.ofEpochMilli(generatedAtMs), context.scheduledAt),
        )
        val reasonKeys = validation.reasonKeys()
        if (validation is ScheduleValidation.Blocked) {
            val shortOnly = reasonKeys == listOf(ComplianceReasonKey.NOTICE_TOO_SHORT)
            val suggestedAt = if (shortOnly) suggestSameTime(context, Instant.ofEpochMilli(generatedAtMs)) else null
            return@transactionWithResult NoticeGeneration.Blocked(reasonKeys, context.scheduledAt, suggestedAt)
        }

        val fullText = renderNotice(
            recipientName = request.recipientName,
            senderName = request.senderName,
            address = context.address,
            inspectionType = context.inspectionType,
            scheduledAt = context.scheduledAt,
        )
        val id = uuid.next()
        database.noticeQueries.insert(
            id = id,
            inspection_id = request.inspectionId,
            full_text = fullText,
            generated_at = generatedAtMs,
            scheduled_at = context.scheduledAt.toEpochMilli(),
            sent_via = null,
            sent_at = null,
            lead_hours = Duration.between(Instant.ofEpochMilli(generatedAtMs), context.scheduledAt).toHours(),
            validation_snapshot = validation.snapshot(),
            updated_at = generatedAtMs,
        )
        NoticeGeneration.Created(database.noticeQueries.selectById(id).executeAsOne().toRecord())
    }

    /** The first of the next [NOTICE_SUGGESTION_DAYS] local days, at the scheduled local time, that the same check passes. */
    private fun suggestSameTime(context: NoticeContext, noticeGivenAt: Instant): Instant? {
        val requested = context.scheduledAt.atZone(zone)
        return (1L..NOTICE_SUGGESTION_DAYS).map { requested.plusDays(it) }
            .filter { it.toLocalTime() == requested.toLocalTime() } // A daylight saving gap lacks that local time.
            .map { it.toInstant() }
            .firstOrNull { compliance.validateSchedule(context.scheduleRequest(noticeGivenAt, it)) is ScheduleValidation.Pass }
    }

    fun copy(noticeId: String): NoticeCopy? = database.noticeQueries.selectById(noticeId).executeAsOneOrNull()
        ?.takeIf { it.deleted_at == null }
        ?.let { NoticeCopy(it.full_text) }

    fun recordDelivery(
        noticeId: String,
        method: NoticeDeliveryMethod,
        deliveredAt: Instant,
    ): NoticeDeliveryResult = saveDelivery(noticeId, deliveredAt) { leadHours, snapshot, nowMs ->
        database.noticeQueries.recordDelivery(
            sent_via = method.name,
            sent_at = deliveredAt.toEpochMilli(),
            lead_hours = leadHours,
            validation_snapshot = snapshot,
            updated_at = nowMs,
            id = noticeId,
        ).value
    }

    /** Replaces a recorded delivery after the same checks. AlreadyRecorded means that both values are the current ones. */
    fun correctDelivery(noticeId: String, method: NoticeDeliveryMethod, deliveredAt: Instant): NoticeDeliveryResult = database.transactionWithResult {
        checkNotNull(database.noticeQueries.selectById(noticeId).executeAsOneOrNull()?.takeIf { it.deleted_at == null }?.sent_at) { "no delivery is recorded: $noticeId" }
        val sentAt = Instant.ofEpochMilli(deliveredAt.toEpochMilli()) // The checks judge the time that the row stores.
        val current = record(noticeId)
        if (current.deliveryMethod == method && current.deliveredAt == sentAt) return@transactionWithResult NoticeDeliveryResult.AlreadyRecorded(current)
        saveDelivery(noticeId, sentAt) { leadHours, snapshot, nowMs ->
            database.noticeDeliveryCorrectionQueries.insert(uuid.next(), method.name, sentAt.toEpochMilli(), leadHours, snapshot, nowMs, noticeId).value
        }
    }

    /** Checks the time and the compliance of a delivery, then calls [write], which returns 1 if it wrote the delivery. */
    private fun saveDelivery(
        noticeId: String,
        deliveredAt: Instant,
        write: (leadHours: Long, snapshot: String, nowMs: Long) -> Long,
    ): NoticeDeliveryResult = database.transactionWithResult {
        val existing = checkNotNull(database.noticeQueries.selectById(noticeId).executeAsOneOrNull()) {
            "no such notice: $noticeId"
        }
        check(existing.deleted_at == null) { "notice is deleted: $noticeId" }
        val recordedAt = Instant.ofEpochMilli(clock.nowMs())
        val generatedAt = Instant.ofEpochMilli(existing.generated_at)
        if (deliveredAt < generatedAt) {
            return@transactionWithResult NoticeDeliveryResult.Rejected(NoticeDeliveryTimeReason.BEFORE_GENERATION)
        }
        if (deliveredAt > recordedAt) {
            return@transactionWithResult NoticeDeliveryResult.Rejected(NoticeDeliveryTimeReason.FUTURE)
        }

        val scheduledAt = Instant.ofEpochMilli(existing.scheduled_at)
        val context = loadContext(existing.inspection_id, activeOnly = false, scheduledAt = scheduledAt)
        val validation = compliance.validateSchedule(context.scheduleRequest(deliveredAt, scheduledAt))
        val reasonKeys = validation.reasonKeys()
        val written = write(Duration.between(deliveredAt, scheduledAt).toHours(), validation.snapshot(), recordedAt.toEpochMilli())
        val notice = record(noticeId)
        if (written != 1L) return@transactionWithResult NoticeDeliveryResult.AlreadyRecorded(notice)
        NoticeDeliveryResult.Recorded(
            notice = notice,
            isCompliant = validation is ScheduleValidation.Pass,
            reasonKeys = reasonKeys,
        )
    }

    /** The notice row with each correction applied in order. */
    private fun record(noticeId: String): NoticeRecord =
        database.noticeDeliveryCorrectionQueries.selectByNotice(noticeId).executeAsList()
            .fold(database.noticeQueries.selectById(noticeId).executeAsOne().toRecord()) { replaced, row ->
                val earlier = NoticeEarlierDelivery(checkNotNull(replaced.deliveryMethod), checkNotNull(replaced.deliveredAt),
                    replaced.validationSnapshot == ScheduleValidation.Pass.snapshot(), Instant.ofEpochMilli(row.corrected_at))
                replaced.copy(deliveryMethod = NoticeDeliveryMethod.valueOf(row.sent_via), deliveredAt = Instant.ofEpochMilli(row.sent_at),
                    leadHours = row.lead_hours, validationSnapshot = row.validation_snapshot,
                    earlierDeliveries = listOf(earlier) + replaced.earlierDeliveries)
            }

    private fun loadContext(
        inspectionId: String,
        activeOnly: Boolean,
        scheduledAt: Instant? = null,
    ): NoticeContext {
        // Generate refuses a soft-deleted inspection; a delivery record still reads one.
        val inspection = database.inspectionQueries.selectById(inspectionId).executeAsOneOrNull()
            ?.takeIf { !activeOnly || it.deleted_at == null }
        checkNotNull(inspection) { "no such active inspection: $inspectionId" }
        val property = if (activeOnly) {
            database.propertyQueries.selectActiveById(inspection.property_id).executeAsOneOrNull()
        } else {
            database.propertyQueries.selectAnyById(inspection.property_id).executeAsOneOrNull()
        }
        checkNotNull(property) { "no such property: ${inspection.property_id}" }

        // The one full read: ComplianceEngine needs every active inspection and the current id, unfiltered.
        // A delivery record of a soft-deleted inspection adds that row once, so the current id names a history row.
        val active = database.inspectionQueries.selectActive().executeAsList()
        val history = (if (inspection.deleted_at == null) active else active + inspection).map {
            ExistingScheduledEntry(
                entryId = it.id,
                propertyId = it.property_id,
                entryPurpose = ENTRY_PURPOSE,
                inspectionType = it.type,
                scheduledAt = Instant.ofEpochMilli(it.scheduled_at),
            )
        }
        return NoticeContext(
            inspectionId = inspection.id,
            propertyId = property.id,
            address = property.address,
            inspectionType = inspection.type,
            isBoardingHouse = property.is_boarding_house == 1L,
            scheduledAt = scheduledAt ?: Instant.ofEpochMilli(inspection.scheduled_at),
            history = history,
        )
    }

    private fun renderNotice(
        recipientName: String,
        senderName: String,
        address: String,
        inspectionType: String,
        scheduledAt: Instant,
    ): String {
        val scheduled = DATE_TIME.format(scheduledAt.atZone(zone))
        val type = inspectionType.lowercase().replaceFirstChar { it.titlecase(Locale.ENGLISH) }
        return """
            Kia ora $recipientName,

            This notice is intended to meet the minimum 48-hour notice period for an inspection under the Residential Tenancies Act 1986.
            Property: $address
            Inspection: $type
            Scheduled: $scheduled
            MyInspection prepared this notice but did not send it.

            Regards,
            $senderName

            您好，$recipientName：

            此通知用于满足《1986 年住宅租赁法》规定的巡检至少提前 48 小时通知期。
            物业：$address
            巡检类型：$type
            预定时间：$scheduled
            MyInspection 仅生成此通知，并未发送。

            $senderName
        """.trimIndent()
    }

    private data class NoticeContext(
        val inspectionId: String,
        val propertyId: String,
        val address: String,
        val inspectionType: String,
        val isBoardingHouse: Boolean,
        val scheduledAt: Instant,
        val history: List<ExistingScheduledEntry>,
    ) {
        fun scheduleRequest(noticeGivenAt: Instant, scheduledAt: Instant) = ScheduleRequest(
            propertyId = propertyId,
            entryPurpose = ENTRY_PURPOSE,
            inspectionType = inspectionType,
            isBoardingHouse = isBoardingHouse,
            scheduledAt = scheduledAt,
            noticeGivenAt = noticeGivenAt,
            tenantConsented = false,
            existingEntries = history,
            currentEntryId = inspectionId,
        )
    }

    private companion object {
        const val ENTRY_PURPOSE = "inspection"
        val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm z", Locale.ENGLISH)
    }
}

private fun ScheduleValidation.reasonKeys(): List<ComplianceReasonKey> = Collections.unmodifiableList(
    when (this) {
        ScheduleValidation.Pass -> emptyList()
        is ScheduleValidation.Blocked -> reasons.map { it.key }
    },
)

private fun ScheduleValidation.snapshot(): String = when (this) {
    ScheduleValidation.Pass -> "{\"status\":\"PASS\",\"reasons\":[]}"
    is ScheduleValidation.Blocked -> reasons.joinToString(
        prefix = "{\"status\":\"BLOCKED\",\"reasons\":[\"",
        postfix = "\"]}",
        separator = "\",\"",
    ) { it.key.name }
}

private fun NoticeRow.toRecord() = NoticeRecord(
    id = id,
    inspectionId = inspection_id,
    fullText = full_text,
    generatedAt = Instant.ofEpochMilli(generated_at),
    scheduledAt = Instant.ofEpochMilli(scheduled_at),
    deliveryMethod = sent_via?.let(NoticeDeliveryMethod::valueOf),
    deliveredAt = sent_at?.let(Instant::ofEpochMilli),
    leadHours = lead_hours,
    validationSnapshot = validation_snapshot,
)
