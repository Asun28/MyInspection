package nz.myinspection.app.export.pdf

import java.io.OutputStream
import nz.myinspection.core.report.TextFontRole
import nz.myinspection.core.report.pdf.PdfDrawOp

/** One platform PDF document, created per execution. [writeTo] writes to the caller's stream and never closes it. */
interface PdfExecutionDocument {
    fun startPage(number: Int, widthPt: Int, heightPt: Int): PdfExecutionPage
    fun writeTo(out: OutputStream)
    fun close()
}

/** One started page: [draw] draws one op as the program gives it, and [finish] ends the page in its document. */
interface PdfExecutionPage {
    fun draw(op: PdfDrawOp)
    fun finish()
}

/** The text call of one page canvas: a measured line, its font role and size, and its position, all as given. */
fun interface PdfTextCanvas {
    fun drawText(text: String, role: TextFontRole, fontSizePt: Double, xPt: Int, baselineYPt: Double)
}
