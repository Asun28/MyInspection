package nz.myinspection.core.application

import java.io.*
import nz.myinspection.core.media.*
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
    /** The stored file of this same report changed or is gone, or a receipt of another report names its path. Nothing was written. */
    data object TakenByEarlier : ReportExportOutcome
    /** No finalized inspection has this id: it is a draft, deleted or unknown. */
    data object NotFinalized : ReportExportOutcome
    /** The stored rows do not give the data hash of the inspection, or a report cannot show them. */
    data object RowsDamaged : ReportExportOutcome
    /** The photos that the report names with [references] have no stored file. No report was made. */
    class PhotosMissing internal constructor(val references: List<String>) : ReportExportOutcome
    /** The files of the camera photos that the report names with [references] do not have the bytes that the app stored. No report was made. */
    class PhotosChanged internal constructor(val references: List<String>) : ReportExportOutcome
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
    val content = try {
        val report = FinalizedReports(database).read(inspectionId) ?: return@ReportExports ReportExportOutcome.NotFinalized
        ReportContentAdapter().adapt(report.snapshot, audience, provenance = report.provenance)
    } catch (refusal: RuntimeException) {
        // The reader and the projection refuse rows with these four. On Android a failed query is a RuntimeException too, and it says nothing about the rows.
        if (refusal is IllegalStateException || refusal is IllegalArgumentException || refusal is NoSuchElementException || refusal is NullPointerException)
            return@ReportExports ReportExportOutcome.RowsDamaged
        throw refusal
    }
    var written = false
    val export = try {
        ReportPublisher(this, reportRoot).publish(content, quality) { out ->
            written = true
            // Only a new report needs the photos. It takes no guard, because no photo cleanup deletes a photo of a finalized inspection.
            val photos = storedPhotos(content, mediaRoot)
            pdf.write(content, quality, { photos.getValue(it).inputStream() }, out)
        }
    } catch (failure: Exception) {
        if (failure is UnusablePhotos) return@ReportExports failure.outcome
        // The first text comes from the system, the second one from SQLite for the receipt.
        val text = failure.message.orEmpty()
        if ("No space left on device" in text || "database or disk is full" in text) return@ReportExports ReportExportOutcome.NoSpace
        throw failure
    }
    when (export) {
        is VerifiedReportArtifact -> if (written) ReportExportOutcome.Made(export) else ReportExportOutcome.AlreadyThere(export)
        ReportExport.ReceiptTaken -> ReportExportOutcome.TakenByEarlier
        ReportExport.Unavailable -> ReportExportOutcome.Unavailable
    }
}

private class UnusablePhotos(val outcome: ReportExportOutcome) : Exception()

/**
 * The stored file of each photo in [content] by its id. It throws [UnusablePhotos] for a path that leaves [mediaRoot], that reaches an alias or that has no file,
 * and then for a camera photo whose file does not have the hash of its row. The row of an imported photo holds the hash of the source file, so nothing tells whether its stored file changed.
 */
private fun ApplicationAssembly.storedPhotos(content: ReportContent, mediaRoot: File): Map<String, File> {
    val photos = content.rooms.flatMap { room -> room.photos + room.items.flatMap { it.photos } }
    val files = photos.associateWith { photo ->
        val path = database.photoQueries.selectById(photo.id).executeAsOne().rel_path
        // isSafe checks the normalized path, so that one is opened: a link before a ".." must not lead out of the root.
        File(mediaRoot, path).normalize().takeIf { NoFollowLeafDeletion.isSafe(mediaRoot, path) && it.isFile }
    }
    val missing = files.filterValues { it == null }.keys
    if (missing.isNotEmpty()) throw UnusablePhotos(ReportExportOutcome.PhotosMissing(missing.map { it.reference }))
    val stored = files.mapValues { checkNotNull(it.value) }
    val changed = stored.filter { (photo, file) -> photo.source == PhotoSource.CAMERA.name && file.inputStream().use(StreamDigests::digest).sha256 != photo.contentHash }.keys
    if (changed.isNotEmpty()) throw UnusablePhotos(ReportExportOutcome.PhotosChanged(changed.map { it.reference }))
    return stored.mapKeys { it.key.id }
}
