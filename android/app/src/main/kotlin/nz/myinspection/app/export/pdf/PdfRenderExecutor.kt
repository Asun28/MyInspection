package nz.myinspection.app.export.pdf

import java.io.OutputStream
import nz.myinspection.core.report.pdf.PdfRenderProgram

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
