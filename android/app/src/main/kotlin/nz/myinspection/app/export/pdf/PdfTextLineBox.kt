package nz.myinspection.app.export.pdf

// RED stub (T3-PDF-TEXT-LINE-BOX): the types compile, the function ignores its input.
data class PdfGlyphBounds(val topPt: Double, val bottomPt: Double)

data class PdfTextLineBox(val glyphTopPt: Double, val glyphBottomPt: Double, val baselineOffsetPt: Double)

@Suppress("UNUSED_PARAMETER")
internal fun pdfTextLineBox(lines: List<String>, bounds: List<PdfGlyphBounds?>, lineHeightPt: Int): PdfTextLineBox =
    PdfTextLineBox(0.0, 0.0, 0.0)
