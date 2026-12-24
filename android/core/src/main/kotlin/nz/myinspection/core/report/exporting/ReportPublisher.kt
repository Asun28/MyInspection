package nz.myinspection.core.report.exporting

import java.io.File
import java.io.OutputStream
import nz.myinspection.core.application.ApplicationAssembly
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.pdf.PdfExportQuality

/** One PDF report on this device whose file was reopened and verified, and which a receipt names. It says nothing about a delivery or a backup. */
class VerifiedReportArtifact internal constructor(val inspectionId: String, val audience: Audience, val quality: PdfExportQuality,
    val semanticFingerprint: String, val sha256: String, val byteSize: Long, internal val relPath: String) : ReportExport

sealed interface ReportExport {
    /** A PDF receipt stands in the way: it is one of this inspection, or it names the path of this report. Nothing was written. */
    data object ReceiptTaken : ReportExport
    /** The write gate of the assembly refused the receipt. */
    data object Unavailable : ReportExport
}

/** Stub: it writes nothing. */
internal class ReportPublisher(private val assembly: ApplicationAssembly, private val root: File) {
    fun publish(content: ReportContent, quality: PdfExportQuality, write: (OutputStream) -> Unit): ReportExport = ReportExport.Unavailable
}
