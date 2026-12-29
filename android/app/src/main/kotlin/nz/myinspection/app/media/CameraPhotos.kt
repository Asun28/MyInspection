package nz.myinspection.app.media

import android.graphics.*
import java.io.File
import nz.myinspection.core.application.PhotoRun
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.*

/** One photo of the camera, in memory only: its [jpeg], the clockwise turn that makes it upright, and the time of the shutter, which the report prints. */
class TakenPhoto(val jpeg: ByteArray, val rotationDegrees: Int, val takenAtMs: Long)

/** The bitmap steps of one camera photo; the JVM test fakes them. bounds gives a size of 0 or less when unreadable. */
internal interface CameraSteps<B : Any> {
    fun bounds(jpeg: ByteArray): Pair<Int, Int>
    fun decode(jpeg: ByteArray, sampleSize: Int): B?
    fun ingest(bitmap: B, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile): PhotoIngestOutcome
    fun recycle(bitmap: B)
}

internal class AndroidCameraSteps(private val mediaRoot: File, private val photoRun: PhotoRun) : CameraSteps<Bitmap> {
    private fun read(jpeg: ByteArray, options: BitmapFactory.Options) = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
    override fun bounds(jpeg: ByteArray) = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { read(jpeg, it) }.let { it.outWidth to it.outHeight }
    override fun decode(jpeg: ByteArray, sampleSize: Int): Bitmap? = read(jpeg, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    override fun ingest(bitmap: Bitmap, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile) =
        CameraPhotoIngestPipeline.ingest(bitmap, orientation, photoId, mediaRoot, target, photoRun, takenAtMs, photoRun::activeAssets, { profile })
    override fun recycle(bitmap: Bitmap) = bitmap.recycle()
}

/** Stores photos that the camera took, one at a time in the process and never beside an import, because the memory limit counts one photo. */
class CameraPhotos internal constructor(private val profiles: PhotoQualityProfileSource, private val budgetBytes: () -> Long, private val steps: CameraSteps<*>) {
    /** Stores [photo] for [target], a room or an item by its stable id. Blocking: call it off the main thread. It throws the failure of a file. A second call with the same photo is safe, because core records a photo once for its target. */
    fun save(photo: TakenPhoto, target: PhotoTarget): PhotoIngestOutcome = synchronized(onePhoto) { steps.store(photo, target) }

    private fun <B : Any> CameraSteps<B>.store(photo: TakenPhoto, target: PhotoTarget): PhotoIngestOutcome {
        val (width, height) = bounds(photo.jpeg)
        val orientation = when (photo.rotationDegrees) { 90 -> 6; 180 -> 3; 270 -> 8; else -> 1 }
        val profile = profiles.snapshotForNewPhoto(); val sample = ImportBounds.sampleSize(width, height, profile)
        ImportBounds.check(width, height, budgetBytes(), profile, orientation, sample).rejectionOrNull()?.let { return it }
        val bitmap = decode(photo.jpeg, sample) ?: return PhotoIngestOutcome.RejectedUndecodable(width, height)
        return try { ingest(bitmap, orientation, Uuid7Generator().next(), target, photo.takenAtMs, profile) } finally { recycle(bitmap) }
    }
}
