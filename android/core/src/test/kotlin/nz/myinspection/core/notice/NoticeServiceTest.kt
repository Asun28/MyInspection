package nz.myinspection.core.notice

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.compliance.ComplianceConfigLoader
import nz.myinspection.core.compliance.ComplianceEngine
import nz.myinspection.core.compliance.ComplianceReasonKey
import nz.myinspection.core.compliance.ComplianceTestFixtures
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.db.Uuid7RandomSource
import nz.myinspection.core.db.assertUuidV7Ids
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoticeServiceTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var uuid: Uuid7Generator
    private lateinit var inspectionId: String
    private var clockMs = 0L
    private val reads = mutableListOf<String>()

    private val zone = ZoneId.of("Pacific/Auckland")
    private val scheduledAt = ZonedDateTime.of(2026, 8, 21, 10, 0, 0, 0, zone).toInstant()

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(QueryRecorder(driver, reads))
        clockMs = scheduledAt.minus(Duration.ofHours(72)).toEpochMilli()
        uuid = Uuid7Generator(ClockMs { clockMs }, Uuid7RandomSource { 0L })

        val propertyId = DbTestFixtures.insertProperty(db, uuid, clockMs)
        val templateId = DbTestFixtures.insertTemplateVersion(db, uuid, now = clockMs)
        inspectionId = uuid.next()
        db.inspectionQueries.insert(
            id = inspectionId,
            type = "ROUTINE",
            property_id = propertyId,
            tenancy_id = null,
            template_version_id = templateId,
            scheduled_at = scheduledAt.toEpochMilli(),
            previous_inspection_id = null,
            baseline_inspection_id = null,
            status = "DRAFT",
            finalized_at = null,
            data_hash = null,
            created_at = clockMs,
            updated_at = clockMs,
        )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `generation blocked by compliance writes no notice`() {
        // Break caught: persisting before the compliance verdict, or ignoring NOTICE_TOO_SHORT.
        clockMs = scheduledAt.minus(Duration.ofHours(40)).toEpochMilli()

        val result = service().generate(request())

        val blocked = assertIs<NoticeGeneration.Blocked>(result)
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), blocked.reasonKeys)
        assertTrue(db.noticeQueries.selectByInspection(inspectionId).executeAsList().isEmpty())
    }

    @Test
    fun `generate writes a UUIDv7 notice id`() {
        createNotice()
        assertUuidV7Ids(driver, "notice")
    }

    @Test
    fun `generate reads the full history once and the current inspection by id`() {
        // Break caught: a second full history read; issue 618 measured two reads of 1,001 rows.
        val current = db.inspectionQueries.selectById(inspectionId).executeAsOne()
        fun finalizedRoutine(propertyId: String, at: Instant) = db.inspectionQueries.insert(uuid.next(), "ROUTINE",
            propertyId, null, current.template_version_id, at.toEpochMilli(), null, null, "FINALIZED", clockMs, "h", clockMs, clockMs)
        reads.clear()
        db.inspectionQueries.selectById(inspectionId).executeAsOne()
        db.inspectionQueries.selectActive().executeAsList()
        val labels = mapOf(reads[0] to "by id", reads[1] to "full")
        fun generateReasons(): List<ComplianceReasonKey> {
            reads.clear()
            val reasons = (service().generate(request()) as? NoticeGeneration.Blocked)?.reasonKeys.orEmpty()
            assertEquals(listOf("by id", "full"), reads.mapNotNull(labels::get))
            return reasons
        }

        assertEquals(emptyList(), generateReasons()) // 1 active row: the current draft.
        finalizedRoutine(current.property_id, scheduledAt.minus(Duration.ofDays(51)))
        val otherProperty = DbTestFixtures.insertProperty(db, uuid, clockMs)
        db.transaction { repeat(999) { finalizedRoutine(otherProperty, scheduledAt) } }
        clockMs = scheduledAt.minus(Duration.ofHours(40)).toEpochMilli()
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), generateReasons()) // 1,001 active rows.
        finalizedRoutine(current.property_id, scheduledAt.minus(Duration.ofDays(27)))
        val both = listOf(ComplianceReasonKey.NOTICE_TOO_SHORT, ComplianceReasonKey.FREQUENCY_LIMIT)
        assertEquals(both, generateReasons())
        assertEquals(1, db.noticeQueries.selectByInspection(inspectionId).executeAsList().size)
    }

    @Test
    fun `a deleted inspection cannot generate and its earlier notice still records delivery`() {
        // Break caught: generate accepting a soft-deleted inspection, or the delivery record refusing one.
        val created = createNotice()
        assertEquals(1L, db.inspectionQueries.discardDraft(deleted_at = clockMs, id = inspectionId).value)
        val refused = assertFailsWith<IllegalStateException> { service().generate(request()) }
        assertEquals("no such active inspection: $inspectionId", refused.message)

        val sentAt = scheduledAt.minus(Duration.ofHours(60))
        clockMs = sentAt.toEpochMilli()
        assertIs<NoticeDeliveryResult.Recorded>(service().recordDelivery(created.notice.id, NoticeDeliveryMethod.SMS, sentAt))
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()
        assertEquals(Triple("SMS", sentAt.toEpochMilli(), 60L), Triple(row.sent_via, row.sent_at, row.lead_hours))
        assertEquals(1, db.noticeQueries.selectByInspection(inspectionId).executeAsList().size)
    }

    @Test
    fun `blocked reasons expose bilingual corrective copy`() {
        val text = noticeReasonText(ComplianceReasonKey.NOTICE_TOO_SHORT)

        assertEquals(
            "The required notice period has not been met. Choose a later inspection time.",
            text.english,
        )
        assertEquals("尚未满足规定的通知期限。请选择更晚的巡检时间。", text.chinese)
        assertTrue(ComplianceReasonKey.entries.all { reason ->
            noticeReasonText(reason).let { it.english.isNotBlank() && it.chinese.isNotBlank() }
        })
    }

    @Test
    fun `passing generation persists the rendered bilingual audit snapshot`() {
        // Break caught: storing a template reference/recomputed value instead of the rendered historical snapshot.
        val created = createNotice()
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()

        assertEquals(inspectionId, row.inspection_id)
        assertEquals(clockMs, row.generated_at)
        assertEquals(scheduledAt.toEpochMilli(), row.scheduled_at)
        assertEquals(72L, row.lead_hours)
        assertEquals("{\"status\":\"PASS\",\"reasons\":[]}", row.validation_snapshot)
        assertNull(row.sent_via)
        assertNull(row.sent_at)
        assertEquals(row.full_text, created.notice.fullText)
        assertTrue(row.full_text.contains("Property: 12 Test St"))
        assertTrue(row.full_text.contains("Scheduled: 2026-08-21 10:00 NZST"))
        assertTrue(row.full_text.contains("minimum 48-hour notice period"))
        assertTrue(row.full_text.contains("物业：12 Test St"))
        assertTrue(row.full_text.contains("至少提前 48 小时"))
        assertTrue(row.full_text.endsWith("Landlord A"))
    }

    @Test
    fun `copy returns the full text but never records delivery or leaks the address in lock screen copy`() {
        // Break caught: treating clipboard success as sent, or exposing the address in an ambient summary.
        val created = createNotice()

        val copy = service().copy(created.notice.id)
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()

        assertEquals(created.notice.fullText, copy?.fullText)
        assertEquals("Inspection notice ready to copy", copy?.lockScreenText)
        assertTrue(copy?.isSensitive == true)
        assertFalse(copy!!.lockScreenText.contains("12 Test St"))
        assertNull(row.sent_via)
        assertNull(row.sent_at)
        assertEquals("{\"status\":\"PASS\",\"reasons\":[]}", row.validation_snapshot)
    }

    @Test
    fun `late delivery is recorded honestly as blocked and the first record is locked`() {
        // Break caught: silently preserving the generation-time pass or allowing a later overwrite.
        val created = createNotice()
        val sentAt = scheduledAt.minus(Duration.ofHours(40))
        clockMs = sentAt.plusSeconds(10).toEpochMilli()

        val first = assertIs<NoticeDeliveryResult.Recorded>(
            service().recordDelivery(created.notice.id, NoticeDeliveryMethod.EMAIL, sentAt),
        )
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), first.reasonKeys)
        assertFalse(first.isCompliant)
        val presentation = recordedNoticeStatus(first.isCompliant)
        assertEquals("⚠ Delivery recorded — notice period failed", presentation.label)
        assertTrue(presentation.isError)

        val firstRow = db.noticeQueries.selectById(created.notice.id).executeAsOne()
        assertEquals("EMAIL", firstRow.sent_via)
        assertEquals(sentAt.toEpochMilli(), firstRow.sent_at)
        assertEquals(40L, firstRow.lead_hours)
        assertEquals(
            "{\"status\":\"BLOCKED\",\"reasons\":[\"NOTICE_TOO_SHORT\"]}",
            firstRow.validation_snapshot,
        )

        val second = service().recordDelivery(
            created.notice.id,
            NoticeDeliveryMethod.SMS,
            scheduledAt.minus(Duration.ofHours(60)),
        )
        assertIs<NoticeDeliveryResult.AlreadyRecorded>(second)
        assertEquals(firstRow, db.noticeQueries.selectById(created.notice.id).executeAsOne())
    }

    @Test
    fun `delivery at exactly 48 hours remains compliant and records the selected method`() {
        // Break caught: changing the inclusive 48-hour boundary to an exclusive comparison in this workflow.
        val created = createNotice()
        val sentAt = scheduledAt.minus(Duration.ofHours(48))
        clockMs = sentAt.plusSeconds(10).toEpochMilli()

        val result = assertIs<NoticeDeliveryResult.Recorded>(
            service().recordDelivery(created.notice.id, NoticeDeliveryMethod.LETTER, sentAt),
        )
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()

        assertTrue(result.isCompliant)
        assertEquals(emptyList(), result.reasonKeys)
        assertEquals("LETTER", row.sent_via)
        assertEquals(48L, row.lead_hours)
        assertEquals("{\"status\":\"PASS\",\"reasons\":[]}", row.validation_snapshot)
    }

    @Test
    fun `a delivery after the inspection is deleted is judged at the notice time with the deleted row in the history`() {
        // Break caught: INVALID_HISTORY_ENTRY, since the active history lacks the deleted current row (issue 631).
        val created = createNotice()
        reschedule(local(8, 21, 20)) // The row leaves the visit window after generation; the notice keeps 10:00.
        val deletedAt = clockMs
        assertEquals(1L, db.inspectionQueries.discardDraft(deleted_at = deletedAt, id = inspectionId).value)
        val sentAt = scheduledAt.minus(Duration.ofHours(60))
        clockMs = sentAt.toEpochMilli()
        val rejected = listOf(created.notice.generatedAt.minusSeconds(1), sentAt.plusSeconds(1))
            .map { assertIs<NoticeDeliveryResult.Rejected>(deliver(created, it)).reason }
        assertEquals(listOf(NoticeDeliveryTimeReason.BEFORE_GENERATION, NoticeDeliveryTimeReason.FUTURE), rejected)
        val recorded = assertIs<NoticeDeliveryResult.Recorded>(deliver(created, sentAt))
        assertEquals(true to emptyList(), recorded.isCompliant to recorded.reasonKeys)
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()
        assertEquals(listOf<Any?>("SMS", sentAt.toEpochMilli(), 60L, "{\"status\":\"PASS\",\"reasons\":[]}"),
            listOf(row.sent_via, row.sent_at, row.lead_hours, row.validation_snapshot))
        assertIs<NoticeDeliveryResult.AlreadyRecorded>(deliver(created, sentAt))
        assertEquals(row, db.noticeQueries.selectById(created.notice.id).executeAsOne())
        assertEquals(deletedAt, db.inspectionQueries.selectById(inspectionId).executeAsOne().deleted_at)
    }

    @Test
    fun `a delivery after the inspection is deleted keeps its genuine reasons and a malformed history row`() {
        // Break caught: a supplement that replaces the active history, or a fix that hides INVALID_HISTORY_ENTRY.
        val first = createNotice()
        val second = createNotice()
        addRoutine(scheduledAt.minus(Duration.ofDays(27))) // An active Routine of the same property, after generation.
        assertEquals(1L, db.inspectionQueries.discardDraft(deleted_at = clockMs, id = inspectionId).value)
        clockMs = scheduledAt.minus(Duration.ofHours(40)).toEpochMilli()
        fun reasons(created: NoticeGeneration.Created) =
            assertIs<NoticeDeliveryResult.Recorded>(deliver(created, Instant.ofEpochMilli(clockMs))).reasonKeys
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT, ComplianceReasonKey.FREQUENCY_LIMIT), reasons(first))
        val template = db.inspectionQueries.selectById(inspectionId).executeAsOne().template_version_id
        db.inspectionQueries.insert("", "ROUTINE", DbTestFixtures.insertProperty(db, uuid, clockMs), null, template,
            scheduledAt.toEpochMilli(), null, null, "DRAFT", null, null, clockMs, clockMs) // Blank id, another property.
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT, ComplianceReasonKey.INVALID_HISTORY_ENTRY), reasons(second))
    }

    private fun deliver(created: NoticeGeneration.Created, at: Instant) =
        service().recordDelivery(created.notice.id, NoticeDeliveryMethod.SMS, at)

    private fun correct(created: NoticeGeneration.Created, method: NoticeDeliveryMethod, at: Instant) =
        service().correctDelivery(created.notice.id, method, at)
    private fun hoursBefore(hours: Long) = scheduledAt.minus(Duration.ofHours(hours))

    @Test
    fun `each correction is judged again and keeps the notice row and every earlier delivery`() {
        // Break caught: an overwritten first record, a kept old result, or an earlier delivery without its result or moment.
        val created = createNotice()
        clockMs = hoursBefore(30).toEpochMilli()
        assertIs<NoticeDeliveryResult.Recorded>(deliver(created, hoursBefore(60)))
        val row = db.noticeQueries.selectById(created.notice.id).executeAsOne()
        val firstMoment = scheduledAt.plus(Duration.ofDays(5)) // After the inspection.
        clockMs = firstMoment.toEpochMilli()
        val late = assertIs<NoticeDeliveryResult.Recorded>(correct(created, NoticeDeliveryMethod.SMS, hoursBefore(40)))
        assertEquals(false to listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), late.isCompliant to late.reasonKeys)
        assertEquals("{\"status\":\"BLOCKED\",\"reasons\":[\"NOTICE_TOO_SHORT\"]}", late.notice.validationSnapshot)
        val sms = NoticeEarlierDelivery(NoticeDeliveryMethod.SMS, hoursBefore(60), true, firstMoment)
        assertEquals(listOf(sms), late.notice.earlierDeliveries)

        assertEquals(1L, db.inspectionQueries.discardDraft(deleted_at = clockMs, id = inspectionId).value)
        clockMs = firstMoment.plusSeconds(60).toEpochMilli()
        val last = assertIs<NoticeDeliveryResult.Recorded>(correct(created, NoticeDeliveryMethod.LETTER, hoursBefore(50)))
        val failed = NoticeEarlierDelivery(NoticeDeliveryMethod.SMS, hoursBefore(40), false, Instant.ofEpochMilli(clockMs))
        assertEquals(created.notice.copy(deliveryMethod = NoticeDeliveryMethod.LETTER, deliveredAt = hoursBefore(50), leadHours = 50,
            earlierDeliveries = listOf(failed, sms)), last.notice)
        assertEquals(row, db.noticeQueries.selectById(created.notice.id).executeAsOne())
        assertUuidV7Ids(driver, "notice_delivery_correction")
        assertEquals(last.notice, assertIs<NoticeDeliveryResult.AlreadyRecorded>(deliver(created, hoursBefore(60))).notice)
    }

    @Test
    fun `a correction writes nothing for the current values, a refused time, or a notice that is unsent or deleted`() {
        // Break caught: a second row for a repeated tap, or a correction that skips the limits of the first record.
        val created = createNotice()
        clockMs = hoursBefore(30).toEpochMilli()
        for (id in listOf(created.notice.id, "unknown")) assertEquals("no delivery is recorded: $id", assertFailsWith<IllegalStateException> {
            service().correctDelivery(id, NoticeDeliveryMethod.SMS, hoursBefore(20)) // A future time.
        }.message)
        val first = assertIs<NoticeDeliveryResult.Recorded>(deliver(created, hoursBefore(30))).notice
        assertEquals(NoticeDeliveryResult.AlreadyRecorded(first), correct(created, NoticeDeliveryMethod.SMS, hoursBefore(30)))
        assertEquals(listOf(NoticeDeliveryTimeReason.BEFORE_GENERATION, NoticeDeliveryTimeReason.FUTURE),
            listOf(created.notice.generatedAt.minusSeconds(1), hoursBefore(30).plusSeconds(1))
                .map { assertIs<NoticeDeliveryResult.Rejected>(correct(created, NoticeDeliveryMethod.SMS, it)).reason })
        fun methods() = db.noticeDeliveryCorrectionQueries.selectByNotice(created.notice.id).executeAsList().map { it.sent_via }
        assertEquals(emptyList(), methods())
        val email = assertIs<NoticeDeliveryResult.Recorded>(correct(created, NoticeDeliveryMethod.EMAIL, hoursBefore(30))).notice
        assertEquals(NoticeDeliveryResult.AlreadyRecorded(email), correct(created, NoticeDeliveryMethod.EMAIL, hoursBefore(30).plusNanos(1)))
        clockMs = hoursBefore(31).toEpochMilli() // The clock of the phone goes back past the current delivery.
        assertEquals(NoticeDeliveryResult.AlreadyRecorded(email), correct(created, NoticeDeliveryMethod.EMAIL, hoursBefore(30)))
        driver.execute(null, "UPDATE notice SET deleted_at = 1", 0)
        for (hours in listOf(60L, 30L)) assertFailsWith<IllegalStateException> { correct(created, NoticeDeliveryMethod.EMAIL, hoursBefore(hours)) }
        assertEquals(listOf("EMAIL"), methods())
    }

    @Test
    fun `delivery outside generation and current time is rejected without writing or locking`() {
        // Break caught: accepting a forged pre-generation backdate or a future delivery timestamp.
        val created = createNotice()
        clockMs = scheduledAt.minus(Duration.ofHours(40)).toEpochMilli()

        val beforeGeneration = assertIs<NoticeDeliveryResult.Rejected>(
            service().recordDelivery(
                created.notice.id,
                NoticeDeliveryMethod.EMAIL,
                created.notice.generatedAt.minusSeconds(1),
            ),
        )
        assertEquals(NoticeDeliveryTimeReason.BEFORE_GENERATION, beforeGeneration.reason)
        assertNull(db.noticeQueries.selectById(created.notice.id).executeAsOne().sent_at)

        val future = assertIs<NoticeDeliveryResult.Rejected>(
            service().recordDelivery(
                created.notice.id,
                NoticeDeliveryMethod.EMAIL,
                Instant.ofEpochMilli(clockMs).plusSeconds(1),
            ),
        )
        assertEquals(NoticeDeliveryTimeReason.FUTURE, future.reason)
        assertNull(db.noticeQueries.selectById(created.notice.id).executeAsOne().sent_at)

        assertIs<NoticeDeliveryResult.Recorded>(
            service().recordDelivery(created.notice.id, NoticeDeliveryMethod.EMAIL, Instant.ofEpochMilli(clockMs)),
        )
    }

    @Test
    fun `a block for short notice alone suggests the next day at the same local time`() {
        // Break caught: no suggestion, or one that the same check refuses when the user generates again.
        shortNotice()
        val blocked = blocked()
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), blocked.reasonKeys)
        val text = noticeSuggestionText(blocked, zone)
        assertEquals("First available date at the same time in the next 7 days: 22 Aug 2026, 10:00.", text?.english)
        assertEquals("未来 7 天同一时刻的首个可选日期：2026年8月22日 10:00。", text?.chinese)
        assertAdopted(local(8, 22, 10))
    }

    @Test
    fun `the suggestion keeps the local time across the daylight saving change`() {
        // Break caught: adding 24 hours, which reads 11:00 after the clocks go forward on 27 Sep.
        shortNotice(local(9, 26, 10))
        assertAdopted(local(9, 27, 10))
    }

    @Test
    fun `a suggestion follows the current history and generation checks it again`() {
        // Break caught: a candidate judged by notice length alone, or a suggestion trusted after the history changed.
        shortNotice()
        assertEquals(local(8, 22, 10), blocked().suggestedAt)
        addRoutine(local(9, 18, 12)) // 28 days after 21 Aug passes; 28 days after 22 to 28 Aug does not.
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT) to null, blocked().let { it.reasonKeys to it.suggestedAt })
        reschedule(local(8, 22, 10))
        assertEquals(listOf(ComplianceReasonKey.FREQUENCY_LIMIT), blocked().reasonKeys)
    }

    @Test
    fun `no passing day within seven days gives no suggestion`() {
        // Break caught: a search past the seventh day, which finds 29 Aug at exactly 48 hours.
        clockMs = scheduledAt.plus(Duration.ofDays(6)).toEpochMilli()
        val blocked = blocked()
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT), blocked.reasonKeys)
        assertNull(blocked.suggestedAt)
        assertNull(noticeSuggestionText(blocked, zone))
    }

    @Test
    fun `a block with a second reason gives no suggestion`() {
        // Break caught: a suggestion while short notice is not the only reason; 22 Aug would pass.
        addRoutine(local(7, 25, 10))
        shortNotice()
        val blocked = blocked()
        assertEquals(listOf(ComplianceReasonKey.NOTICE_TOO_SHORT, ComplianceReasonKey.FREQUENCY_LIMIT), blocked.reasonKeys)
        assertNull(blocked.suggestedAt)
    }

    @Test
    fun `a local time that the daylight saving change skips is not suggested on that day`() {
        // Break caught: suggesting 03:30 on 27 Sep, where 02:30 does not exist, or trying the next day only.
        shortNotice(local(9, 26, 2, 30))
        assertAdopted(local(9, 28, 2, 30), ComplianceTestFixtures.configJson(windowStart = "00:00"))
    }

    @Test
    fun `every block states the entered time in both languages, with or without a suggestion`() {
        // Break caught: the entered time only beside a suggestion (issue 627), or a time other than the refused one.
        fun entered(english: String, chinese: String) = NoticeReasonText("Entered inspection time: $english.", "已填巡检时间：$chinese。")
        fun panel() = blocked().let { Triple(it.reasonKeys, it.suggestedAt, noticeEnteredTimeText(it, zone)) }
        val short = listOf(ComplianceReasonKey.NOTICE_TOO_SHORT)
        val at0930 = entered("24 Aug 2026, 09:30", "2026年8月24日 09:30")
        reschedule(local(8, 21, 20)) // 72 hours of notice, but 20:00 is outside the visit window.
        assertEquals(Triple(listOf(ComplianceReasonKey.OUTSIDE_VISIT_WINDOW), null, entered("21 Aug 2026, 20:00", "2026年8月21日 20:00")), panel())
        shortNotice(local(8, 24, 9, 30))
        assertEquals(Triple(short, local(8, 25, 9, 30), at0930), panel())
        clockMs = local(8, 30, 9, 30).toEpochMilli() // No day of the next 7 has 48 hours of notice.
        assertEquals(Triple(short, null, at0930), panel())
        addRoutine(local(7, 28, 9, 30)) // 27 days before 24 Aug; 25 Aug would clear both reasons.
        shortNotice(local(8, 24, 9, 30))
        assertEquals(Triple(short + ComplianceReasonKey.FREQUENCY_LIMIT, null, at0930), panel())
    }

    private fun local(month: Int, day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2026, month, day, hour, minute, 0, 0, zone).toInstant()
    private fun reschedule(at: Instant) = driver.execute(null, "UPDATE inspection SET scheduled_at = ${at.toEpochMilli()} WHERE id = '$inspectionId'", 0)
    private fun shortNotice(at: Instant = scheduledAt) = reschedule(at).also { clockMs = at.minus(Duration.ofHours(40)).toEpochMilli() }
    private fun addRoutine(at: Instant) = db.inspectionQueries.selectById(inspectionId).executeAsOne().let {
        db.inspectionQueries.insert(uuid.next(), "ROUTINE", it.property_id, null, it.template_version_id, at.toEpochMilli(),
            null, null, "DRAFT", null, null, clockMs, clockMs)
    }
    private fun blocked(config: String = ComplianceTestFixtures.configJson()): NoticeGeneration.Blocked {
        val before = db.inspectionQueries.selectById(inspectionId).executeAsOne()
        return assertIs<NoticeGeneration.Blocked>(service(config).generate(request())).also {
            assertTrue(db.noticeQueries.selectByInspection(inspectionId).executeAsList().isEmpty())
            assertEquals(before, db.inspectionQueries.selectById(inspectionId).executeAsOne())
        }
    }
    private fun assertAdopted(at: Instant, config: String = ComplianceTestFixtures.configJson()) {
        assertEquals(at, blocked(config).suggestedAt)
        reschedule(at)
        assertEquals(at, assertIs<NoticeGeneration.Created>(service(config).generate(request())).notice.scheduledAt)
    }

    private fun service(config: String = ComplianceTestFixtures.configJson()): NoticeService = NoticeService(
        database = db,
        compliance = ComplianceEngine(
            ComplianceConfigLoader.load(config.encodeToByteArray()).config,
        ),
        uuid = uuid,
        clock = ClockMs { clockMs },
    )

    private fun request() = NoticeComposeRequest(
        inspectionId = inspectionId,
        recipientName = "Tenant T",
        senderName = "Landlord A",
    )

    private fun createNotice(): NoticeGeneration.Created =
        assertIs<NoticeGeneration.Created>(service().generate(request()))
}

/** Records the SQL of each query, so that a test counts the reads of one call. */
private class QueryRecorder(private val delegate: SqlDriver, private val reads: MutableList<String>) : SqlDriver by delegate {
    override fun <R> executeQuery(identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                                  binders: (SqlPreparedStatement.() -> Unit)?): QueryResult<R> =
        delegate.executeQuery(identifier, sql, mapper, parameters, binders).also { reads += sql }
}
