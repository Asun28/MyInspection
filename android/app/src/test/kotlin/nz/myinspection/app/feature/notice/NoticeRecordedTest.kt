package nz.myinspection.app.feature.notice

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.core.notice.NoticeCopy
import nz.myinspection.core.notice.NoticeDeliveryMethod
import nz.myinspection.core.notice.NoticeEarlierDelivery

/** What a recorded notice shows of its delivery, and what a copy of it reports. */
class NoticeRecordedTest {
    private val zone = ZoneId.of("Pacific/Auckland")
    private val time = Instant.parse("2026-12-22T01:05:00Z")
    private val recorded = NoticeComposeUi(NoticeUiStatus.RECORDED, deliveryMethod = NoticeDeliveryMethod.SMS, deliveryTime = time)
    private val corrected = recorded.copy(
        earlierDeliveries = listOf(
            NoticeEarlierDelivery(NoticeDeliveryMethod.EMAIL, time, false, Instant.parse("2026-12-26T20:15:00Z")),
            NoticeEarlierDelivery(NoticeDeliveryMethod.SMS, time.minusSeconds(3600), true, Instant.parse("2026-12-23T01:00:00Z")),
        ),
    )

    @Test
    fun `a recorded delivery reads its method and its local time`() {
        val lines = NoticeDeliveryMethod.entries.map { recordedDeliveryText(recorded.copy(deliveryMethod = it), zone) }
        assertEquals(listOf("Text message (SMS)", "Email", "Letter").map { "Delivery: $it, 22 Dec 2026, 14:05" }, lines)
    }

    @Test
    fun `no other status and no incomplete record gives a delivery line`() {
        val others = (NoticeUiStatus.entries - NoticeUiStatus.RECORDED).map { recorded.copy(status = it) }
        val states = others + recorded.copy(deliveryMethod = null) + recorded.copy(deliveryTime = null)
        assertEquals(List(6) { null }, states.map { recordedDeliveryText(it, zone) })
    }

    @Test
    fun `each earlier delivery reads its method, its time, its own result and the time of its correction, in the given order`() {
        val email = "Earlier record: Email, 22 Dec 2026, 14:05. Compliance: Fail. Corrected: 27 Dec 2026, 09:15."
        val sms = "Earlier record: Text message (SMS), 22 Dec 2026, 13:05. Compliance: Pass. Corrected: 23 Dec 2026, 14:00."
        assertEquals(listOf(email, sms), earlierDeliveryTexts(corrected, zone))
    }

    @Test
    fun `each earlier delivery reads on a recorded notice only`() {
        val others = (NoticeUiStatus.entries - NoticeUiStatus.RECORDED).map { corrected.copy(status = it) }
        assertEquals(List(4) { emptyList<String>() }, others.map { earlierDeliveryTexts(it, zone) })
    }

    @Test
    fun `a copy writes the text and then reports it, a recorded notice only writes it, and no text does neither`() {
        fun events(status: NoticeUiStatus, copy: NoticeCopy?) = buildList<String> {
            copyNotice(status, onCopy = { copy }, write = { add("write ${it.fullText}") }, onCopied = { add("copied") })
        }
        val copy = NoticeCopy("Sample notice")
        listOf(NoticeUiStatus.VALID, NoticeUiStatus.COPIED).forEach { assertEquals(listOf("write Sample notice", "copied"), events(it, copy)) }
        assertEquals(listOf("write Sample notice"), events(NoticeUiStatus.RECORDED, copy))
        assertEquals(emptyList(), events(NoticeUiStatus.VALID, null))
    }
}
