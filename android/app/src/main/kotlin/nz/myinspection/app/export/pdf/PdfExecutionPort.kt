package nz.myinspection.app.export.pdf

import java.io.OutputStream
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
