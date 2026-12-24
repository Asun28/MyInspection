package nz.myinspection.core.report.exporting

import java.io.File
import java.io.OutputStream
import nz.myinspection.core.application.ApplicationAssembly
import nz.myinspection.core.application.GatedWrite
import nz.myinspection.core.media.StreamDigest
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.content.ReportContent
import nz.myinspection.core.report.pdf.PdfArtifactPaths
import nz.myinspection.core.report.pdf.PdfExportQuality

/** One PDF report on this device whose file was reopened and verified, and which a receipt names. It says nothing about a delivery or a backup. */
class VerifiedReportArtifact internal constructor(val inspectionId: String, val audience: Audience, val quality: PdfExportQuality,
    val semanticFingerprint: String, val sha256: String, val byteSize: Long, internal val relPath: String) : ReportExport

sealed interface ReportExport {
    /**
     * A PDF receipt stands in the way, and nothing was written. Either the receipt of this inspection, audience and quality names another path
     * or a file that changed or is gone, or another receipt names the path of this report.
     */
    data object ReceiptTaken : ReportExport
    /** The write gate of the assembly refused the receipt. */
    data object Unavailable : ReportExport
}

/** Publishes one PDF report at a time under [root]: the verified file first, then its receipt, then the artifact. An exact repeat gives the stored report. */
internal class ReportPublisher(private val assembly: ApplicationAssembly, root: File) {
    private val files = ReportFiles(root)

    fun publish(content: ReportContent, quality: PdfExportQuality, write: (OutputStream) -> Unit): ReportExport = synchronized(LOCK) {
        val id = content.identity.inspectionId
        // The fingerprint is part of the file name, because no column of the receipt names the content.
        val relPath = PdfArtifactPaths.reportRelPath(content.identity.propertyId, "$id-${content.semanticFingerprint}", content.audience, quality)
        fun artifact(digest: StreamDigest) =
            VerifiedReportArtifact(id, content.audience, quality, content.semanticFingerprint, digest.sha256, digest.sizeBytes, relPath)
        val receipts = assembly.database.mediaArchiveQueries.selectAllReportExportReceipts().executeAsList()
        val own = receipts.find { it.inspection_id == id && it.audience == content.audience.name && it.quality == quality.name }
        if (own != null) {
            val expected = StreamDigest(own.content_hash, own.byte_size)
            return if (own.rel_path == relPath && files.holds(relPath, expected)) artifact(expected) else ReportExport.ReceiptTaken
        }
        // The table does not check which path a receipt names, so another receipt can name this one.
        if (receipts.any { it.rel_path == relPath }) return ReportExport.ReceiptTaken
        val digest = files.write(relPath, write)
        val stored = assembly.gatedWrite {
            assembly.database.reportInterchangeQueries.insertFormatExportReceipt(assembly.ids.next(), id, content.audience.name, quality.name,
                relPath, digest.sha256, digest.sizeBytes, assembly.clock.nowMs(), "PDF")
        }
        if (stored !is GatedWrite.Done) return ReportExport.Unavailable
        artifact(digest)
    }

    private companion object { val LOCK = Any() } // one for the process: two publishers could write one path at the same time
}
