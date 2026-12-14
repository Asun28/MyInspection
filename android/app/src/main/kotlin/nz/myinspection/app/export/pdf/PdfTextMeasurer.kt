package nz.myinspection.app.export.pdf

import nz.myinspection.core.report.MeasuredText
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.TextFontRole
import nz.myinspection.core.report.TextLanguage
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.TextMetricSnapshot
import nz.myinspection.core.report.TextStyle

/** The platform text metrics of one font role and size, in PDF points. */
interface PdfFontMetricsPort {
    /** The number of leading characters of [text] whose advance fits [maxWidthPt]. */
    fun fitCount(role: TextFontRole, fontSizePt: Double, text: String, maxWidthPt: Double): Int

    /** The integer glyph bounds of [line] relative to its baseline, or null when the platform reports no ink. */
    fun glyphBounds(role: TextFontRole, fontSizePt: Double, line: String): PdfGlyphBounds?
}

/** RED skeleton: the whole text as one line with a fixed snapshot. */
class PdfReportTextMeasurer(
    @Suppress("unused") private val typography: ReportTypography,
    @Suppress("unused") private val port: PdfFontMetricsPort,
) : TextMeasurer {
    override fun measure(text: String, language: TextLanguage, style: TextStyle, widthMm: Int): MeasuredText =
        MeasuredText(listOf(text), 1, TextMetricSnapshot(TextStyle.BODY, TextLanguage.EN, TextFontRole.LATIN_SANS, 1.0, 0.0, 0.0, 0.0))
}
