package nz.myinspection.core.application

import java.io.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.ReportContentAdapter
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.exporting.*
import nz.myinspection.core.report.pdf.PdfExportQuality

/** Writes [content] as a PDF into [out] and leaves [out] open. [openPhoto] opens the stored file of a photo that [content] holds. */
fun interface ReportPdfWriter {
    fun write(content: ReportContent, quality: PdfExportQuality, openPhoto: (photoId: String) -> InputStream, out: OutputStream)
}

/** What one export gave. No result says that a report was sent or backed up. */
sealed interface ReportExportOutcome {
    /** The report was written and verified now. */
    class Made internal constructor(val artifact: VerifiedReportArtifact) : ReportExportOutcome
    /** An earlier export made this same report, and its file still has the stored hash. Nothing was written. */
    class AlreadyThere internal constructor(val artifact: VerifiedReportArtifact) : ReportExportOutcome
    /** The one receipt for this audience and quality is of an earlier version of the report, or the stored file changed or is gone. Nothing was written. */
    data object TakenByEarlier : ReportExportOutcome
    /** No finalized inspection has this id: it is a draft, deleted or unknown. */
    data object NotFinalized : ReportExportOutcome
    /** The stored rows do not give the data hash of the inspection, or a report cannot show them. */
    data object RowsDamaged : ReportExportOutcome
    /** The photos that the report names with [references] have no stored file. No report was made. */
    class PhotosMissing internal constructor(val references: List<String>) : ReportExportOutcome
    /** The device has no room for the file or for its receipt. */
    data object NoSpace : ReportExportOutcome
    /** The closed write gate of the assembly refused the receipt of a new report. A stored report still gives [AlreadyThere]. */
    data object Unavailable : ReportExportOutcome
}

/** Exports finalized inspections as verified files on this device. Blocking, for a minute or more: call it off the main thread. */
fun interface ReportExports {
    /** The PDF of [inspectionId] for [audience], without the private photos. A failure that [ReportExportOutcome] does not name is thrown. */
    fun exportPdf(inspectionId: String, audience: Audience, quality: PdfExportQuality): ReportExportOutcome
}

/** The exports of this assembly: the files go under [reportRoot], the photos come from [mediaRoot]. The screens get only [ReportExports], which names no file. */
fun ApplicationAssembly.reportExports(reportRoot: File, mediaRoot: File, pdf: ReportPdfWriter) = ReportExports { inspectionId, audience, quality ->
    val report = FinalizedReports(database).read(inspectionId) ?: return@ReportExports ReportExportOutcome.NotFinalized
    val content = ReportContentAdapter().adapt(report.snapshot, audience, provenance = report.provenance)
    var written = false
    val export = ReportPublisher(this, reportRoot).publish(content, quality) { out ->
        written = true
        pdf.write(content, quality, { File(mediaRoot, database.photoQueries.selectById(it).executeAsOne().rel_path).inputStream() }, out)
    }
    when (export) {
        is VerifiedReportArtifact -> if (written) ReportExportOutcome.Made(export) else ReportExportOutcome.AlreadyThere(export)
        ReportExport.ReceiptTaken -> ReportExportOutcome.TakenByEarlier
        ReportExport.Unavailable -> ReportExportOutcome.Unavailable
    }
}
