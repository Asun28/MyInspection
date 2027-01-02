package nz.myinspection.core.application

import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.PhotoRunItem
import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.PhotoAssociationRecorder
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoPathContext
import nz.myinspection.core.media.PhotoReplaceResult
import nz.myinspection.core.media.PhotoReplacer
import nz.myinspection.core.media.PhotoSource
import nz.myinspection.core.media.PhotoTarget

/** The result of a photo write in the record step of an ingest. */
sealed interface PhotoWrite<out T> {
    data class Done<T>(val result: T) : PhotoWrite<T>
    /** The assembly is retired; nothing was written, and the publication lease of the ingest owns a new file. */
    data object Unavailable : PhotoWrite<Nothing>
    /** The room has this photo already, for another target or in another file. Nothing was written. Only [PhotoRun.record] and [PhotoRun.save] give it. */
    data object AlreadyInRoom : PhotoWrite<Nothing>
}

/** The photo writes of the capture screens (context/DESIGN.md, Photo run). Blocking: call them off the main thread. */
interface PhotoRun {
    /** Runs [ingest], which writes a photo file and then its record, as one write of the app, so that a restore waits for both. Null: the assembly is retired or asks for a restore, and [ingest] did not run. */
    fun <T : Any> storing(ingest: () -> T): T?

    /** The items of the room that a photo run visits (InspectionRepository.photoRunItems). */
    fun items(inspectionId: String, roomInstanceId: String): List<PhotoRunItem>

    /** Records the landed photo of [plan] for item [stableId]; [rateOk] also rates an unrated item OK, in the same transaction (PhotoRunSave).
     *  In an active draft, a photo that the item already has gives Recorded with the id of that photo, and the item is rated by the same rule. */
    fun save(inspectionId: String, roomInstanceId: String, stableId: String, rateOk: Boolean, plan: PhotoIngestPlan, photoId: String,
             source: PhotoSource, exifTimeMs: Long?, discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult>

    /** Records the landed photo of [plan] on the target of [oldPhotoId] and removes the old one, in one transaction (PhotoReplacer). */
    fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult>

    /** The property and the inspection of the room, which name the folder of a new file. Throws without that room, as [record] does. */
    fun pathContext(roomInstanceId: String): PhotoPathContext

    /** The stored files of [propertyId] with this content, as PhotoIngest.plan takes them. */
    fun activeAssets(propertyId: String, contentHash: String): List<String>

    /** Where the file of the photo [photoId] is below the media root, or null when no active photo has this id. */
    fun storedPath(photoId: String): String?

    /** Records the landed photo of [plan] outside a run: as a photo of the room, or of the item that [target] names by its stable id. It changes no rating.
     *  A photo that the target already has gives Recorded with the id of that photo. After the draft recheck refuses, the publication lease of the ingest owns a new file. */
    fun record(plan: PhotoIngestPlan, photoId: String, target: PhotoTarget, source: PhotoSource, exifTimeMs: Long?,
               discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult>
}

internal class PhotoRunCommand(private val assembly: ApplicationAssembly) : PhotoRun {
    private val db = assembly.database
    private val recorder = PhotoAssociationRecorder(assembly.database, assembly.clock)
    private val replacer = PhotoReplacer(assembly.database, recorder, assembly.clock)
    private val repository = InspectionRepository(assembly.database, assembly.ids, assembly.clock)
    private val runSave = PhotoRunSave(assembly.database, repository)

    override fun <T : Any> storing(ingest: () -> T): T? = (assembly.gatedWrite(ingest) as? GatedWrite.Done)?.value

    override fun items(inspectionId: String, roomInstanceId: String): List<PhotoRunItem> =
        repository.photoRunItems(inspectionId, roomInstanceId)

    override fun save(inspectionId: String, roomInstanceId: String, stableId: String, rateOk: Boolean, plan: PhotoIngestPlan, photoId: String,
                      source: PhotoSource, exifTimeMs: Long?, discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult> {
        var isElsewhere = false
        val write = write { runSave.save(inspectionId, roomInstanceId, stableId, rateOk) { target ->
            when (val before = storedBefore(plan, target)) {
                null -> recorder.record(plan, photoId, target, source, exifTimeMs, discard)
                is PhotoWrite.Done -> if (recheckDraft(db, inspectionId, roomInstanceId = null) == null) before.result // The insert of a rating does not see that the draft was discarded.
                    else PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false)
                else -> PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = false).also { isElsewhere = true } // rolls the rating back
            }
        } }
        return if (isElsewhere) PhotoWrite.AlreadyInRoom else write
    }

    override fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                         discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult> =
        write { replacer.replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard) }

    override fun pathContext(roomInstanceId: String): PhotoPathContext = recorder.resolvePathContext(roomInstanceId)

    override fun activeAssets(propertyId: String, contentHash: String): List<String> =
        db.photoQueries.selectActiveAssetsByPropertyAndContentHash(propertyId, contentHash).executeAsList()

    override fun storedPath(photoId: String): String? =
        db.photoQueries.selectById(photoId).executeAsOneOrNull()?.takeIf { it.deleted_at == null }?.rel_path

    override fun record(plan: PhotoIngestPlan, photoId: String, target: PhotoTarget, source: PhotoSource, exifTimeMs: Long?,
                        discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult> = gated { db.transactionWithResult {
        require(target.inspectionItemId == null) { "a photo outside a run names its item by the stable id, not by the row" }
        // The insert of a room photo does not see that the draft was discarded.
        if (recheckDraft(db, pathContext(target.roomInstanceId).inspectionId, roomInstanceId = null) != null)
            PhotoWrite.Done(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = plan is PhotoIngestPlan.WriteNewAsset))
        else storedBefore(plan, target) ?: PhotoWrite.Done(recorder.record(plan, photoId, target, source, exifTimeMs, discard))
    } }

    /** The answer for a photo that the room has already, else null. idx_photo_active (Photo.sq) holds one active row per room and content, so a second insert would throw. */
    private fun storedBefore(plan: PhotoIngestPlan, target: PhotoTarget): PhotoWrite<PhotoAssociationResult>? {
        if (plan !is PhotoIngestPlan.ReuseExistingAsset) return null
        val same = db.photoQueries.selectByRoomInstance(target.roomInstanceId).executeAsList().find { it.content_hash == plan.contentHash } ?: return null
        // A photo of an imported report names only the row of its item. A room photo names neither.
        val item = same.item_stable_id ?: same.inspection_item_id?.let { db.inspectionItemQueries.selectById(it).executeAsOne().stable_id }
        return if (item == target.itemStableId && same.rel_path == plan.relPath) PhotoWrite.Done(PhotoAssociationResult.Recorded(same.id, same.rel_path, reusedExistingAsset = true)) else PhotoWrite.AlreadyInRoom
    }

    private fun <T> write(block: () -> T): PhotoWrite<T> = gated { PhotoWrite.Done(block()) }

    private fun <T> gated(block: () -> PhotoWrite<T>): PhotoWrite<T> = when (val write = assembly.gatedWrite(block)) {
        is GatedWrite.Done -> write.value
        GatedWrite.Closed -> PhotoWrite.Unavailable
    }
}

/** The photo writes of this assembly. */
fun ApplicationAssembly.photoRun(): PhotoRun = PhotoRunCommand(this)

/** The photo writes of one photo run. An item photo that [PhotoRun.record] gets goes through [PhotoRun.save], so with [rateOk] an unrated item gets its OK in the same transaction.
 *  A photo of the room and each other call go on as before. [PhotoRun.save] takes no privacy mark, so a marked item photo throws and is not recorded without its mark. */
fun PhotoRun.inRun(rateOk: Boolean): PhotoRun = object : PhotoRun by this {
    override fun record(plan: PhotoIngestPlan, photoId: String, target: PhotoTarget, source: PhotoSource, exifTimeMs: Long?, discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult> {
        val stableId = target.itemStableId ?: return this@inRun.record(plan, photoId, target, source, exifTimeMs, discard)
        require(!target.privacyFlag) { "a photo run stores no privacy mark" }
        return save(pathContext(target.roomInstanceId).inspectionId, target.roomInstanceId, stableId, rateOk, plan, photoId, source, exifTimeMs, discard)
    }
}
