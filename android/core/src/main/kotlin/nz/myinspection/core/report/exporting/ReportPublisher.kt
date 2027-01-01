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
     * A PDF receipt names the path of this report, and nothing was written. Either it is a receipt of this report and the file changed or is gone,
     * or it is a receipt of another report.
     */
    data object ReceiptTaken : ReportExport
    /** The write gate of the assembly refused the receipt. */
    data object Unavailable : ReportExport
}

/**
 * Publishes one PDF report at a time under [root]: the verified file first, then its receipt, then the artifact. An exact repeat gives the stored report.
 * Another content of the same report gets its own file and the receipt. The earlier file and its superseded receipt stay as proof of what was exported.
 */
internal class ReportPublisher(private val assembly: ApplicationAssembly, root: File) {
    private val files = ReportFiles(root)

    fun publish(content: ReportContent, quality: PdfExportQuality, write: (OutputStream) -> Unit): ReportExport = synchronized(LOCK) {
        val id = content.identity.inspectionId
        // The fingerprint is part of the file name, because no column of the receipt names the content.
        val relPath = PdfArtifactPaths.reportRelPath(content.identity.propertyId, "$id-${content.semanticFingerprint}", content.audience, quality)
        fun artifact(digest: StreamDigest) =
            VerifiedReportArtifact(id, content.audience, quality, content.semanticFingerprint, digest.sha256, digest.sizeBytes, relPath)
        val receipts = assembly.database.mediaArchiveQueries.selectAllReportExportReceipts().executeAsList()
        // The current receipt and the superseded ones, which have a mark after the inspection id.
        val own = receipts.filter { it.inspection_id.substringBefore('#') == id && it.audience == content.audience.name && it.quality == quality.name }
        own.find { it.rel_path == relPath }?.let {
            val expected = StreamDigest(it.content_hash, it.byte_size)
            return if (files.holds(relPath, expected)) artifact(expected) else ReportExport.ReceiptTaken
        }
        // The table does not check which path a receipt names, so another receipt can name this one.
        if (receipts.any { it.rel_path == relPath }) return ReportExport.ReceiptTaken
        val digest = files.write(relPath, write)
        val stored = assembly.gatedWrite {
            val queries = assembly.database.reportInterchangeQueries
            // Two statements without a transaction: a full disk can end a transaction, and the rollback then throws and hides the full disk.
            // A stop between them loses no proof. The next export of this content adds the receipt.
            // The empty transaction throws when SQLite is still inside one whose COMMIT failed. The two statements would then be lost.
            assembly.database.transaction { }
            own.find { it.inspection_id == id }?.let { queries.supersedeFormatExportReceipt(it.id) }
            queries.insertFormatExportReceipt(assembly.ids.next(), id, content.audience.name, quality.name,
                relPath, digest.sha256, digest.sizeBytes, assembly.clock.nowMs(), "PDF")
        }
        if (stored !is GatedWrite.Done) return ReportExport.Unavailable
        artifact(digest)
    }

    private companion object { val LOCK = Any() } // one for the process: two publishers could write one path at the same time
}
