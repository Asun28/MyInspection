package nz.myinspection.app.export.pdf

import java.io.InputStream
import java.io.OutputStream
import nz.myinspection.core.report.ReportComposer
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfRenderProgramBuilder

/** Writes one projected report as a PDF. It decides nothing about audience or privacy: it prints what [ReportContent] holds. */
class PdfReportWriter(
    private val measurer: TextMeasurer,
    private val createDocument: (sourceOf: (photoId: String) -> InputStream) -> PdfExecutionDocument,
    private val openPhoto: (relPath: String) -> InputStream,
) {
    /** Writes to [out] and leaves it open. [photoPath] gives the stored path of a photo id. A photo that does not open fails the whole report. */
    fun write(content: ReportContent, quality: PdfExportQuality, photoPath: (photoId: String) -> String, out: OutputStream) {
        val plan = ReportComposer(measurer).compose(content)
        val program = PdfRenderProgramBuilder().build(plan, content.identity.inspectionId, content.semanticFingerprint, quality)
        PdfRenderExecutor { createDocument { openPhoto(photoPath(it)) } }.execute(program, out)
    }
}
