package nz.myinspection.app.export.pdf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.TextFontRole
import nz.myinspection.core.report.TextLanguage
import nz.myinspection.core.report.TextMetricSnapshot
import nz.myinspection.core.report.TextStyle
import nz.myinspection.core.report.TextStyleProfile

class PdfTextMeasurerTest {
    /** One point of advance per character; the bounds of a line come from [bounds]. Records every call. */
    private class FakePort(private val bounds: (String) -> PdfGlyphBounds?) : PdfFontMetricsPort {
        val calls = mutableListOf<String>()
        override fun fitCount(role: TextFontRole, fontSizePt: Double, text: String, maxWidthPt: Double): Int {
            calls += "fit $role $fontSizePt $maxWidthPt $text"
            return minOf(text.length, maxWidthPt.toInt())
        }
        override fun glyphBounds(role: TextFontRole, fontSizePt: Double, line: String): PdfGlyphBounds? {
            calls += "bounds $role $fontSizePt $line"
            return bounds(line)
        }
    }

    // Line boxes: 4mm = 11pt, 6mm = 17pt, 9mm = 26pt. Columns: 2mm = 6pt, 10mm = 28pt.
    private val typography = ReportTypography(TextStyleProfile(20.0, 9), TextStyleProfile(10.0, 6), TextStyleProfile(7.0, 4))
    private val cjk = TextFontRole.CJK_FALLBACK
    private val latin = TextFontRole.LATIN_SANS
    private val bold = TextFontRole.LATIN_BOLD

    @Test
    fun `the style profile, the language role and the column width bind the port calls and the snapshot`() {
        val port = FakePort { PdfGlyphBounds(-8.0, 2.0) }
        val caption = PdfReportTextMeasurer(typography, port).measure("ab", TextLanguage.ZH, TextStyle.CAPTION, 10)
        val title = PdfReportTextMeasurer(typography, port).measure("ab", TextLanguage.EN, TextStyle.TITLE, 10)
        assertEquals(listOf("ab") to 4, caption.lines to caption.lineHeightMm)
        assertEquals(listOf("ab") to 9, title.lines to title.lineHeightMm)
        assertEquals(TextMetricSnapshot(TextStyle.CAPTION, TextLanguage.ZH, cjk, 7.0, 8.5, -8.0, 2.0), caption.metricSnapshot)
        assertEquals(TextMetricSnapshot(TextStyle.TITLE, TextLanguage.EN, bold, 20.0, 16.0, -8.0, 2.0), title.metricSnapshot)
        val calls = listOf("fit $cjk 7.0 28.0 ab", "bounds $cjk 7.0 ab", "fit $bold 20.0 28.0 ab", "bounds $bold 20.0 ab")
        assertEquals(calls, port.calls)
    }

    @Test
    fun `every final line reaches the port once and each request gets a snapshot of its own lines only`() {
        fun port(a: PdfGlyphBounds, b: PdfGlyphBounds) = FakePort { if (it.startsWith("a")) a else b }
        val port = port(PdfGlyphBounds(-9.0, 1.0), PdfGlyphBounds(-6.0, 3.0))
        val measurer = PdfReportTextMeasurer(typography, port)
        val both = measurer.measure("aaaa bbbb", TextLanguage.EN, TextStyle.BODY, 2)
        assertEquals(listOf("aaaa", "bbbb"), both.lines)
        assertEquals(TextMetricSnapshot(TextStyle.BODY, TextLanguage.EN, latin, 10.0, 11.5, -9.0, 3.0), both.metricSnapshot)
        assertEquals(listOf("bounds $latin 10.0 aaaa", "bounds $latin 10.0 bbbb"), port.calls.filter { it.startsWith("b") })
        val second = measurer.measure("bbbb", TextLanguage.EN, TextStyle.BODY, 2).metricSnapshot
        assertEquals(TextMetricSnapshot(TextStyle.BODY, TextLanguage.EN, latin, 10.0, 10.0, -6.0, 3.0), second)
        // Each line alone fits the 17pt BODY box; their union of 18pt does not, so the request is refused.
        val tall = PdfReportTextMeasurer(typography, port(PdfGlyphBounds(-14.0, 1.0), PdfGlyphBounds(-3.0, 4.0)))
        val alone = listOf("aaaa", "bbbb").map { tall.measure(it, TextLanguage.EN, TextStyle.BODY, 2).metricSnapshot }
        assertEquals(listOf(-14.0 to 1.0, -3.0 to 4.0), alone.map { it.glyphTopPt to it.glyphBottomPt })
        assertFailsWith<IllegalArgumentException> { tall.measure("aaaa bbbb", TextLanguage.EN, TextStyle.BODY, 2) }
    }

    @Test
    fun `an empty paragraph reaches the port as a blank line and adds no ink`() {
        val port = FakePort { if (it.isBlank()) null else PdfGlyphBounds(-6.0, 3.0) }
        val measured = PdfReportTextMeasurer(typography, port).measure("aa\n\nbb", TextLanguage.EN, TextStyle.BODY, 10)
        assertEquals(listOf("aa", " ", "bb"), measured.lines)
        assertEquals(listOf("aa", " ", "bb").map { "bounds $latin 10.0 $it" }, port.calls.filter { it.startsWith("b") })
        assertEquals(TextMetricSnapshot(TextStyle.BODY, TextLanguage.EN, latin, 10.0, 10.0, -6.0, 3.0), measured.metricSnapshot)
    }
}
