package nz.myinspection.app.export.pdf

import android.graphics.pdf.PdfDocument
import java.io.InputStream
import java.io.OutputStream
import nz.myinspection.core.report.pdf.PdfDrawOp

/**
 * [PdfExecutionDocument] over one [PdfDocument]. Each page draws through [PdfPageOps]: text on the page canvas with a
 * paint of [paints], the instance whose AndroidPdfFontMetricsPort measured the program, and pictures through the
 * delivered bridge over an [AndroidPdfImagePort] on that canvas. [sourceOf] is the caller's authorized access to the
 * bytes behind a photoId. No JVM test executes this file (PdfDocument and Canvas are device code, L280);
 * AndroidPdfExecutionPortTest reads its source text.
 */
class AndroidPdfExecutionDocument(
    private val paints: PdfTextPaints,
    private val sourceOf: (photoId: String) -> InputStream,
) : PdfExecutionDocument {
    private val document = PdfDocument()

    override fun startPage(number: Int, widthPt: Int, heightPt: Int): PdfExecutionPage {
        val page = document.startPage(PdfDocument.PageInfo.Builder(widthPt, heightPt, number).create())
        val canvas = page.canvas
        val ops = PdfPageOps(
            { text, role, fontSizePt, xPt, baselineYPt ->
                canvas.drawText(text, xPt.toFloat(), baselineYPt.toFloat(), paints.paint(role, fontSizePt))
            },
            PdfImageBridge(AndroidPdfImagePort(sourceOf, canvas)),
        )
        return object : PdfExecutionPage {
            override fun draw(op: PdfDrawOp) = ops.draw(op)
            override fun finish() = document.finishPage(page)
        }
    }

    override fun writeTo(out: OutputStream) = document.writeTo(out)

    override fun close() = document.close()
}
