package nz.myinspection.app.export.pdf

import android.content.res.AssetManager
import java.io.InputStream
import java.io.OutputStream
import nz.myinspection.core.application.ReportPdfWriter
import nz.myinspection.core.report.ReportComposer
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfRenderProgramBuilder

/** Writes one projected report as a PDF. It decides nothing about audience or privacy: it prints what [ReportContent] holds. */
class PdfReportWriter(
    private val measurer: TextMeasurer,
    private val createDocument: (sourceOf: (photoId: String) -> InputStream) -> PdfExecutionDocument,
    private val openPhoto: (photoId: String) -> InputStream,
) {
    /** Writes to [out] and leaves it open. A photo that does not open fails the whole report. */
    fun write(content: ReportContent, quality: PdfExportQuality, out: OutputStream) {
        val plan = ReportComposer(measurer).compose(content)
        val program = PdfRenderProgramBuilder().build(plan, content.identity.inspectionId, content.semanticFingerprint, quality)
        PdfRenderExecutor { createDocument(openPhoto) }.execute(program, out)
    }

    companion object {
        /** The writer of the app. It loads the font of [assets] for each report, so the start of the app loads none. */
        fun of(assets: AssetManager) = ReportPdfWriter { content, quality, openPhoto, out ->
            val paints = PdfTextPaints(assets)
            val measurer = PdfReportTextMeasurer(ReportTypography.DEFAULT, AndroidPdfFontMetricsPort(paints))
            PdfReportWriter(measurer, { AndroidPdfExecutionDocument(paints, it) }, openPhoto).write(content, quality, out)
        }
    }
}
