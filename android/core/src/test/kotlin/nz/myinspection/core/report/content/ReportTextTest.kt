package nz.myinspection.core.report.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import nz.myinspection.core.report.ReportText

class ReportTextTest {
    @Test
    fun `English stands in for a missing translation`() {
        assertEquals("Lounge", ReportText("Lounge").text("zh"))
        assertEquals("Lounge", ReportText("Lounge", mapOf("mi" to "Taiwhanga noho")).text("zh"))
    }

    @Test
    fun `a translation stands under its language tag beside the others`() {
        assertEquals(mapOf("zh" to "客厅"), ReportText("Lounge", "客厅").translations)
        assertEquals("Taiwhanga noho", ReportText("Lounge", mapOf("zh" to "客厅", "mi" to "Taiwhanga noho")).text("mi"))
    }

    @Test
    fun `a later change to the given translations does not reach the text`() {
        val given = mutableMapOf("zh" to "客厅")
        val text = ReportText("Lounge", given)
        given["zh"] = " "
        assertEquals("客厅", text.text("zh"))
        assertFailsWith<UnsupportedOperationException> { (text.translations as MutableMap<String, String>).clear() }
        assertEquals(ReportText("Lounge", "客厅"), text)
        assertEquals(ReportText("Lounge", "客厅").hashCode(), text.hashCode())
        assertNotEquals(ReportText("Lounge"), text)
        assertNotEquals(ReportText("Living room", "客厅"), text)
    }

    @Test
    fun `a blank text, a blank tag and a second English text are refused`() {
        assertFailsWith<IllegalArgumentException> { ReportText(" ", "客厅") }
        assertFailsWith<IllegalArgumentException> { ReportText("Lounge", " ") }
        assertFailsWith<IllegalArgumentException> { ReportText("Lounge", mapOf(" " to "客厅")) }
        assertFailsWith<IllegalArgumentException> { ReportText("Lounge", mapOf("en" to "Living room")) }
    }
}
