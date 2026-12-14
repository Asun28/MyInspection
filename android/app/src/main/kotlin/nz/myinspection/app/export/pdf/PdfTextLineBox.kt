package nz.myinspection.app.export.pdf

/** Integer glyph bounds of one final line in points, relative to its baseline: a negative top is above it. */
data class PdfGlyphBounds(val topPt: Double, val bottomPt: Double)

/** The one signed glyph range of a measured request, and the baseline that centres it in the line box. */
data class PdfTextLineBox(val glyphTopPt: Double, val glyphBottomPt: Double, val baselineOffsetPt: Double)

/**
 * Unites zero with the bounds of every final line of one request and centres that range in [lineHeightPt].
 * A null entry means the platform reported no ink, which only a blank line may report. A range taller than the
 * line box is refused: no line is dropped, no size changes, no tolerance applies and no line gets its own baseline.
 */
internal fun pdfTextLineBox(lines: List<String>, bounds: List<PdfGlyphBounds?>, lineHeightPt: Int): PdfTextLineBox {
    require(lines.isNotEmpty() && lines.size == bounds.size) { "one bounds entry per final line is required" }
    var top = 0.0
    var bottom = 0.0
    lines.zip(bounds).forEach { (line, box) ->
        if (box == null) {
            require(line.isBlank()) { "the platform reported no glyph bounds for the non-blank line '$line'" }
            return@forEach
        }
        require(box.topPt.isFinite() && box.bottomPt.isFinite() && box.topPt <= box.bottomPt) {
            "glyph bounds $box of '$line' are not finite and ordered"
        }
        top = minOf(top, box.topPt)
        bottom = maxOf(bottom, box.bottomPt)
    }
    require(bottom - top <= lineHeightPt) {
        "the glyph range ${bottom - top}pt of the request exceeds its ${lineHeightPt}pt line box"
    }
    return PdfTextLineBox(top, bottom, (lineHeightPt - bottom - top) / 2)
}
