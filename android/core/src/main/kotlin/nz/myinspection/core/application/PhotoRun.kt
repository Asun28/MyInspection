package nz.myinspection.core.application

import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.PhotoRunItem
import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.PhotoAssociationRecorder
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoReplaceResult
import nz.myinspection.core.media.PhotoReplacer
import nz.myinspection.core.media.PhotoSource

/** The result of a photo write in the record step of an ingest. */
sealed interface PhotoWrite<out T> {
    data class Done<T>(val result: T) : PhotoWrite<T>
    /** The assembly is retired; nothing was written, and the publication lease of the ingest owns a new file. */
    data object Unavailable : PhotoWrite<Nothing>
}

/** The photo writes of the capture screens (context/DESIGN.md, Photo run). Blocking: call them off the main thread. */
interface PhotoRun {
    /** The items of the room that a photo run visits (InspectionRepository.photoRunItems). */
    fun items(inspectionId: String, roomInstanceId: String): List<PhotoRunItem>

    /** Records the landed photo of [plan] for item [stableId]; [rateOk] also rates an unrated item OK, in the same transaction (PhotoRunSave). */
    fun save(inspectionId: String, roomInstanceId: String, stableId: String, rateOk: Boolean, plan: PhotoIngestPlan, photoId: String,
             source: PhotoSource, exifTimeMs: Long?, discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult>

    /** Records the landed photo of [plan] on the target of [oldPhotoId] and removes the old one, in one transaction (PhotoReplacer). */
    fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult>
}

internal class PhotoRunCommand(private val assembly: ApplicationAssembly) : PhotoRun {
    private val recorder = PhotoAssociationRecorder(assembly.database, assembly.clock)
    private val replacer = PhotoReplacer(assembly.database, recorder, assembly.clock)
    private val repository = InspectionRepository(assembly.database, assembly.ids, assembly.clock)
    private val runSave = PhotoRunSave(assembly.database, repository)

    override fun items(inspectionId: String, roomInstanceId: String): List<PhotoRunItem> =
        repository.photoRunItems(inspectionId, roomInstanceId)

    override fun save(inspectionId: String, roomInstanceId: String, stableId: String, rateOk: Boolean, plan: PhotoIngestPlan, photoId: String,
                      source: PhotoSource, exifTimeMs: Long?, discard: NewAssetDiscard): PhotoWrite<PhotoAssociationResult> = write {
        runSave.save(inspectionId, roomInstanceId, stableId, rateOk) { recorder.record(plan, photoId, it, source, exifTimeMs, discard) }
    }

    override fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                         discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult> =
        write { replacer.replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard) }

    private fun <T> write(block: () -> T): PhotoWrite<T> = when (val write = assembly.gatedWrite(block)) {
        is GatedWrite.Done -> PhotoWrite.Done(write.value)
        GatedWrite.Closed -> PhotoWrite.Unavailable
    }
}

/** The photo writes of this assembly. */
fun ApplicationAssembly.photoRun(): PhotoRun = PhotoRunCommand(this)
