package nz.myinspection.app.export.pdf

import java.io.OutputStream
import nz.myinspection.core.report.pdf.PdfRenderProgram

/** RED skeleton: returns at once. */
class PdfRenderExecutor(private val createDocument: () -> PdfExecutionDocument) {
    fun execute(program: PdfRenderProgram, out: OutputStream) = Unit
}
