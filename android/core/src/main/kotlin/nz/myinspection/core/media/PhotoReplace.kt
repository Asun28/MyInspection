package nz.myinspection.core.media

import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase

/** The result of [PhotoReplacer.replace]. [PhotoReplacer] deletes no file; the card section Files names the owner of each file. */
sealed interface PhotoReplaceResult {
    data class Replaced(val photoId: String) : PhotoReplaceResult
    /** The old photo is missing or already removed. The recorder did not run; the publication lease owns a new file. */
    data object OldPhotoNotActive : PhotoReplaceResult
    /** The recorder refused the new photo, and its compensation decided a new file. The old photo stays. */
    data class Refused(val rejection: PhotoAssociationResult.RejectedByGuard) : PhotoReplaceResult
    /** The retake has the content hash of the old photo. Nothing was recorded, and the old photo was removed (owner ruling 2026-12-20). */
    data object SameContentOldRemoved : PhotoReplaceResult
}

/** Retake (context/DESIGN.md, Photo run): the new photo takes the target of the old one, and the old one is removed. */
class PhotoReplacer(private val db: MyInspectionDatabase, private val recorder: PhotoAssociationRecorder, private val clock: ClockMs) {
    /** Records the new photo on the target of [oldPhotoId] and soft-deletes [oldPhotoId] in the same transaction. */
    fun replace(
        oldPhotoId: String,
        plan: PhotoIngestPlan,
        photoId: String,
        source: PhotoSource,
        exifTimeMs: Long?,
        discard: NewAssetDiscard,
    ): PhotoReplaceResult = db.transactionWithResult {
        val old = db.photoQueries.selectById(oldPhotoId).executeAsOneOrNull()
        if (old == null || old.deleted_at != null) return@transactionWithResult PhotoReplaceResult.OldPhotoNotActive
        // idx_photo_active (Photo.sq) holds one active row per room and hash, so the recorder would throw: it does not run.
        if (plan.contentHash == old.content_hash) return@transactionWithResult removeOld(oldPhotoId, PhotoReplaceResult.SameContentOldRemoved)
        // A photo saved by stable id is retaken by stable id; insertItemPhoto finds its item row again.
        val target = PhotoTarget(old.room_instance_id, old.inspection_item_id.takeIf { old.item_stable_id == null }, old.privacy_flag == 1L, old.item_stable_id)
        when (val recorded = recorder.record(plan, photoId, target, source, exifTimeMs, discard)) {
            is PhotoAssociationResult.RejectedByGuard -> PhotoReplaceResult.Refused(recorded)
            is PhotoAssociationResult.Recorded -> removeOld(oldPhotoId, PhotoReplaceResult.Replaced(recorded.photoId))
        }
    }

    private fun removeOld(oldPhotoId: String, result: PhotoReplaceResult): PhotoReplaceResult {
        val removed = db.photoQueries.softDelete(deleted_at = clock.nowMs(), id = oldPhotoId).value
        check(removed == 1L) { "the replaced photo $oldPhotoId was not removed" }
        return result
    }
}
