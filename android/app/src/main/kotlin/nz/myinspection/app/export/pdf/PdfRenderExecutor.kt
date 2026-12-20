package nz.myinspection.app.export.pdf

import java.io.OutputStream
import nz.myinspection.core.report.pdf.PdfDrawOp
import nz.myinspection.core.report.pdf.PdfImageOp
import nz.myinspection.core.report.pdf.PdfRenderProgram
import nz.myinspection.core.report.pdf.PdfTextOp

/**
 * Runs a [PdfRenderProgram] in order, one page at a time with each op as given, then writes the document to [out] and
 * closes it. Each started page gets a finish attempt and the document a close attempt, also after a failure. A failure
 * propagates, so only a normal return is success; which of two failures wins is not a contract. [out] stays open.
 */
class PdfRenderExecutor(private val createDocument: () -> PdfExecutionDocument) {
    fun execute(program: PdfRenderProgram, out: OutputStream) {
        val document = createDocument()
        try {
            for (page in program.pages) {
                val started = document.startPage(page.number, page.widthPt, page.heightPt)
                try {
                    page.ops.forEach(started::draw)
                } finally {
                    started.finish()
                }
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
    }
}

/**
 * Draws the ops of one started page. A text op goes to [text] with the line, font role, size and baseline the composer
 * measured; nothing is measured, wrapped or shortened here. An image op goes to [images], the delivered bridge, which
 * returns only after it has drawn and recycled its picture, or throws.
 */
class PdfPageOps(private val text: PdfTextCanvas, private val images: PdfImageBridge<*, *>) {
    fun draw(op: PdfDrawOp) = when (op) {
        is PdfTextOp -> op.metricSnapshot.let { text.drawText(op.text, it.fontRole, it.fontSizePt, op.xPt, op.baselineYPt) }
        is PdfImageOp -> images.draw(op)
    }
}
