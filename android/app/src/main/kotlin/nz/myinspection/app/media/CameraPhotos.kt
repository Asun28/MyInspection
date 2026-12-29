package nz.myinspection.app.media

import android.graphics.*
import java.io.File
import java.io.IOException
import nz.myinspection.core.application.PhotoRun
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.*

/** A part of a JPEG in its own pixels, before a turn. [right] and [bottom] are the first ones outside. */
data class PhotoCut(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    /** This part without the pixels at its edges that make no whole [step]. A decode with that sample size would mix them with pixels outside the part. */
    fun inward(step: Int) = PhotoCut((left + step - 1) / step * step, (top + step - 1) / step * step, right / step * step, bottom / step * step)
}

/** One photo of the camera, in memory only: its [jpeg], the clockwise turn that makes it upright, the time of the shutter, which the report prints, and the [cut] that the preview showed. Nothing outside the cut is stored. */
class TakenPhoto(val jpeg: ByteArray, val rotationDegrees: Int, val takenAtMs: Long, val cut: PhotoCut)

/** The bitmap steps of one camera photo; the JVM test fakes them. bounds gives a size of 0 or less when unreadable. */
internal interface CameraSteps<B : Any> {
    /** See [PhotoRun.storing]. A fake of a test has no gate. */
    fun storing(save: () -> PhotoIngestOutcome): PhotoIngestOutcome? = save()
    fun bounds(jpeg: ByteArray): Pair<Int, Int>
    fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int): B?
    fun ingest(bitmap: B, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?): PhotoIngestOutcome
    fun recycle(bitmap: B)
    fun storedPath(photoId: String): String?
}

internal class AndroidCameraSteps(private val mediaRoot: File, private val photoRun: PhotoRun) : CameraSteps<Bitmap> {
    override fun storing(save: () -> PhotoIngestOutcome) = photoRun.storing(save)
    override fun bounds(jpeg: ByteArray) = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, it) }.let { it.outWidth to it.outHeight }
    @Suppress("DEPRECATION") // the form without the last argument needs API 31
    override fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int): Bitmap? {
        val decoder = try { BitmapRegionDecoder.newInstance(jpeg, 0, jpeg.size, false) } catch (_: IOException) { null } // It throws for a photo that it cannot read, and no second try helps.
        return decoder?.run { try { decodeRegion(Rect(cut.left, cut.top, cut.right, cut.bottom), BitmapFactory.Options().apply { inSampleSize = sampleSize }) } finally { recycle() } }
    }
    override fun ingest(bitmap: Bitmap, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?) =
        CameraPhotoIngestPipeline.ingest(bitmap, orientation, photoId, mediaRoot, target, photoRun, takenAtMs, photoRun::activeAssets, { profile }, replaces = replaces)
    override fun recycle(bitmap: Bitmap) = bitmap.recycle()
    override fun storedPath(photoId: String) = photoRun.storedPath(photoId)
}

/** Stores photos that the camera took, one at a time in the process and never beside an import, because the memory limit counts one photo. */
class CameraPhotos internal constructor(private val profiles: PhotoQualityProfileSource, private val budgetBytes: () -> Long, private val steps: CameraSteps<*>) {
    /** Stores [photo] for [target], a room or an item by its stable id. Blocking: call it off the main thread. It throws the failure of a file. A second call with the same photo is safe, because core records a photo once for its target.
     * With [replaces], the id of a stored photo of that target, the new photo takes its place in one step of core. The old photo stays until core has stored the new one. Only for a photo with the same content core removes the old one and stores nothing: the answer is Unavailable, and a second call stores the photo.
     * Core takes the target of the old photo and does not compare it with [target]: a caller with an id from somewhere else checks that itself. */
    fun save(photo: TakenPhoto, target: PhotoTarget, replaces: String? = null): PhotoIngestOutcome = synchronized(onePhoto) { steps.storing { steps.store(photo, target, replaces) } ?: PhotoIngestOutcome.Unavailable }

    /** True when a whole photo of this size can be stored now, also after a quarter turn. The camera asks for no larger one. */
    fun fits(width: Int, height: Int): Boolean = profiles.snapshotForNewPhoto().let { check(width, height, it, 6, ImportBounds.sampleSize(width, height, it)) } == ImportBoundsResult.Accepted

    private fun check(width: Int, height: Int, profile: PhotoQualityProfile, orientation: Int, sample: Int) = ImportBounds.check(width, height, budgetBytes(), profile, orientation, sample)

    private fun <B : Any> CameraSteps<B>.store(photo: TakenPhoto, target: PhotoTarget, replaces: String?): PhotoIngestOutcome {
        val (width, height) = bounds(photo.jpeg); val shown = photo.cut
        if (shown.left < 0 || shown.top < 0 || shown.right > width || shown.bottom > height) return PhotoIngestOutcome.RejectedUndecodable(width, height) // such a cut is not what the preview showed
        val orientation = when (photo.rotationDegrees) { 90 -> 6; 180 -> 3; 270 -> 8; else -> 1 }
        val profile = profiles.snapshotForNewPhoto(); val sample = ImportBounds.sampleSize(shown.width, shown.height, profile); val cut = shown.inward(sample)
        check(cut.width, cut.height, profile, orientation, sample).rejectionOrNull()?.let { return it }
        val bitmap = decode(photo.jpeg, cut, sample) ?: return PhotoIngestOutcome.RejectedUndecodable(width, height)
        val photoId = Uuid7Generator().next()
        return storedOrThrow(photoId, { storedPath(it) }) { try { ingest(bitmap, orientation, photoId, target, photo.takenAtMs, profile, replaces) } finally { recycle(bitmap) } }
    }
}
