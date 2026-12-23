package nz.myinspection.app.feature.notice

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import nz.myinspection.core.notice.NoticeDeliveryMethod

/** The line above a disabled action of the Notice form names the one input to correct next. */
class NoticeBlockerTest {
    @Test
    fun `Check and generate asks for the recipient name, then the sender name`() {
        val ready = NoticeComposeUi(recipientName = "B", senderName = "A")
        assertEquals("Enter the recipient name.", generateBlocker(NoticeComposeUi()))
        assertEquals("Enter the recipient name.", generateBlocker(ready.copy(recipientName = " ")))
        assertEquals("Enter the sender name.", generateBlocker(ready.copy(senderName = " ")))
        assertNull(generateBlocker(ready))
    }

    @Test
    fun `Record delivery asks for the method, then the time, then a corrected time`() {
        val ready = NoticeComposeUi(deliveryMethod = NoticeDeliveryMethod.EMAIL, deliveryTime = Instant.parse("2026-12-22T01:05:00Z"))
        assertEquals("Choose the delivery method.", recordDeliveryBlocker(NoticeComposeUi()))
        assertEquals("Choose the delivery method.", recordDeliveryBlocker(ready.copy(deliveryMethod = null)))
        assertEquals("Add the delivery time.", recordDeliveryBlocker(ready.copy(deliveryTime = null)))
        assertEquals("Add the delivery time.", recordDeliveryBlocker(ready.copy(deliveryTime = null, deliveryTimeError = "Refused")))
        assertEquals("Correct the delivery time.", recordDeliveryBlocker(ready.copy(deliveryTimeError = "In the future")))
        assertNull(recordDeliveryBlocker(ready))
    }
}
