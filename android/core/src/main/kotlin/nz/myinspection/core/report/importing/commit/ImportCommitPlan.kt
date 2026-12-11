package nz.myinspection.core.report.importing.commit

import java.util.Collections.unmodifiableList
import java.util.Collections.unmodifiableSet
import nz.myinspection.core.report.importing.docx.extract.DocxExtractionManifest
import nz.myinspection.core.report.importing.plan.ImportMappingReceipt
import nz.myinspection.core.report.importing.plan.ImportPrivacy
import nz.myinspection.core.report.importing.plan.ImportReview
import nz.myinspection.core.report.importing.plan.ImportReviewPreview
import nz.myinspection.core.report.importing.plan.ImportRoomInstance
import nz.myinspection.core.report.importing.plan.ImportTarget

/** IMAGE_MISSING and IMAGE_DIGEST_MISMATCH are raised by photo staging, not by [ImportCommitPlan.create]. */
enum class ImportCommitRejection {
    NOT_READY, MANIFEST_MISMATCH, INVALID_SOURCE_SIZE, NOTE_WITHOUT_STATUS, PHOTO_TARGET_UNRATED, IMAGE_MISSING, IMAGE_DIGEST_MISMATCH,
}

class ImportCommitRejected(val code: ImportCommitRejection) : IllegalStateException(code.name)

data class ImportCommitItem(val target: ImportTarget, val status: String, val note: String?)

/** privacyFlag is 1 for TENANT_BELONGINGS and 0 for NO_TENANT_BELONGINGS; sourcePart names the manifest image part. */
data class ImportCommitPhoto(val target: ImportTarget, val privacyFlag: Long, val sourceSha256: String, val sourcePart: String)

/** Pure commit input: a current READY review, its receipt and detached copies of what will be written. */
class ImportCommitPlan private constructor(
    val propertyId: String, val tenancyId: String, val reportDate: String, val templateVersionId: String,
    val templateContentHash: String, rooms: List<ImportRoomInstance>, suppressedStableIds: Set<String>,
    items: List<ImportCommitItem>, photos: List<ImportCommitPhoto>, val receipt: ImportMappingReceipt,
    val sourceSha256: String, val sourceByteSize: Long, val extractorVersion: String, val manifestSha256: String,
) {
    val rooms: List<ImportRoomInstance> = unmodifiableList(rooms.toList())
    val suppressedStableIds: Set<String> = unmodifiableSet(suppressedStableIds.toSet())
    val items: List<ImportCommitItem> = unmodifiableList(items.toList())
    val photos: List<ImportCommitPhoto> = unmodifiableList(photos.toList())

    companion object {
        fun create(review: ImportReview, preview: ImportReviewPreview, manifest: DocxExtractionManifest, sourceByteSize: Long): ImportCommitPlan {
            if (!preview.isReady(review)) reject(ImportCommitRejection.NOT_READY)
            val context = review.plan.context
            if (manifest.normalizedDigest != context.manifestDigest) reject(ImportCommitRejection.MANIFEST_MISMATCH)
            if (sourceByteSize <= 0) reject(ImportCommitRejection.INVALID_SOURCE_SIZE)
            // inspection_item.status is NOT NULL: a note on an unrated target has no row to live in.
            if (review.items.any { it.status == null && it.note != null }) reject(ImportCommitRejection.NOTE_WITHOUT_STATUS)
            val items = review.items.mapNotNull { item -> item.status?.let { ImportCommitItem(item.target, it, item.note) } }
            val rated = items.mapTo(mutableSetOf()) { it.target }
            val photos = review.photos.map { photo ->
                if (photo.target !in rated) reject(ImportCommitRejection.PHOTO_TARGET_UNRATED)
                val flag = if (photo.privacy == ImportPrivacy.TENANT_BELONGINGS) 1L else 0L
                ImportCommitPhoto(photo.target, flag, photo.sourceSha256, manifest.images[photo.source.index].part)
            }
            val binding = requireNotNull(context.template)
            return ImportCommitPlan(
                requireNotNull(context.propertyId), requireNotNull(context.tenancyId), requireNotNull(context.reportDate),
                binding.id, binding.contentHash, context.roomInstances, context.suppressedStableIds, items, photos,
                ImportMappingReceipt.create(review, preview), requireNotNull(context.sourceSha256), sourceByteSize,
                manifest.extractorVersion, context.manifestDigest,
            )
        }

        private fun reject(code: ImportCommitRejection): Nothing = throw ImportCommitRejected(code)
    }
}
