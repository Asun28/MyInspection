package nz.myinspection.core.application

import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.PhotoAssociationRecorder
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
    /** Records the landed photo of [plan] on the target of [oldPhotoId] and removes the old one, in one transaction (PhotoReplacer). */
    fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult>
}

internal class PhotoRunCommand(private val assembly: ApplicationAssembly) : PhotoRun {
    private val recorder = PhotoAssociationRecorder(assembly.database, assembly.clock)
    private val replacer = PhotoReplacer(assembly.database, recorder, assembly.clock)

    override fun replace(oldPhotoId: String, plan: PhotoIngestPlan, photoId: String, source: PhotoSource, exifTimeMs: Long?,
                         discard: NewAssetDiscard): PhotoWrite<PhotoReplaceResult> =
        when (val write = assembly.gatedWrite { replacer.replace(oldPhotoId, plan, photoId, source, exifTimeMs, discard) }) {
            is GatedWrite.Done -> PhotoWrite.Done(write.value)
            GatedWrite.Closed -> PhotoWrite.Unavailable
        }
}

/** The photo writes of this assembly. */
fun ApplicationAssembly.photoRun(): PhotoRun = PhotoRunCommand(this)
