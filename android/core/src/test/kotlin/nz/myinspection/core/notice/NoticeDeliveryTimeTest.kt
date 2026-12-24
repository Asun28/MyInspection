package nz.myinspection.core.notice

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The date and time that the pickers of the delivery form give, as an instant and as the text of the field. */
class NoticeDeliveryTimeTest {
    private val auckland = ZoneId.of("Pacific/Auckland")

    private fun picked(date: String, hour: Int, minute: Int) = deliveryInstant(LocalDate.parse(date), hour, minute, auckland)

    @Test
    fun `a picked date and time is one instant in the zone and reads back unchanged`() {
        assertEquals(Instant.parse("2026-12-22T01:05:00Z"), picked("2026-12-22", 14, 5))
        assertEquals("22 Dec 2026, 14:05", deliveryTimeText(picked("2026-12-22", 14, 5), auckland))
    }

    @Test
    fun `a skipped local time moves one hour later and a repeated one is the first of the two`() {
        assertEquals("27 Sep 2026, 03:30", deliveryTimeText(picked("2026-09-27", 2, 30), auckland))
        assertEquals(Instant.parse("2026-04-04T13:30:00Z"), picked("2026-04-05", 2, 30))
    }
}
