package nz.myinspection.app.export.pdf

import nz.myinspection.core.report.MeasuredText
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.TextFontRole
import nz.myinspection.core.report.TextLanguage
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.TextMetricSnapshot
import nz.myinspection.core.report.TextStyle
import nz.myinspection.core.report.pdf.PdfGeometry

/** The platform text metrics of one font role and size, in PDF points. */
interface PdfFontMetricsPort {
    /** The number of leading characters of [text] whose advance fits [maxWidthPt]. */
    fun fitCount(role: TextFontRole, fontSizePt: Double, text: String, maxWidthPt: Double): Int

    /** The integer glyph bounds of [line] relative to its baseline, or null when the platform reports no ink. */
    fun glyphBounds(role: TextFontRole, fontSizePt: Double, line: String): PdfGlyphBounds?
}

/**
 * [TextMeasurer] over [PdfFontMetricsPort]. The style selects the profile and the language selects the font role;
 * the column width and the line height convert to points through [PdfGeometry]. The final lines come from
 * [pdfTextLineBreak], and the one snapshot of the request is the [pdfTextLineBox] of the bounds of every final line.
 * The measurer keeps no state between requests, and a refusal of either rule propagates as thrown.
 */
class PdfReportTextMeasurer(
    private val typography: ReportTypography,
    private val port: PdfFontMetricsPort,
) : TextMeasurer {
    override fun measure(text: String, language: TextLanguage, style: TextStyle, widthMm: Int): MeasuredText {
        val profile = typography.profileFor(style)
        val role = typography.roleFor(language, style)
        val widthPt = PdfGeometry.mmToPt(widthMm).toDouble()
        val lines = pdfTextLineBreak(text) { port.fitCount(role, profile.fontSizePt, it, widthPt) }
        val bounds = lines.map { port.glyphBounds(role, profile.fontSizePt, it) }
        val box = pdfTextLineBox(lines, bounds, PdfGeometry.mmToPt(profile.lineHeightMm))
        val snapshot = TextMetricSnapshot(
            style, language, role, profile.fontSizePt, box.baselineOffsetPt, box.glyphTopPt, box.glyphBottomPt,
        )
        return MeasuredText(lines, profile.lineHeightMm, snapshot)
    }
}
