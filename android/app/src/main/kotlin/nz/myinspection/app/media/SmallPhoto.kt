package nz.myinspection.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import nz.myinspection.core.application.PhotoRun
import nz.myinspection.core.report.pdf.PdfImageSampling

/**
 * The stored photo [photoId] as a small picture. Null when no active photo has this id, when it has no regular file at a safe path, or when the read ends with an Exception or ended memory.
 * A cancellation and each other Error go through.
 * The long side of the picture has [edgePx] pixels or more, unless the stored photo is smaller. The stored file is upright, so nothing turns it here.
 * Blocking: call it off the main thread.
 */
fun PhotoRuntimeStorage.smallPhoto(photoRun: PhotoRun, photoId: String, edgePx: Int): Bitmap? = readStored(photoRun, photoId) { file ->
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    // A file that does not decode has the size -1. inSampleSize throws for it, so no second decode runs.
    val sample = PdfImageSampling.inSampleSize(bounds.outWidth, bounds.outHeight, edgePx, edgePx)
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}

/** What [read] gives for the file of the active photo [photoId], or null without that photo or a regular file at a safe path. An Exception and ended memory give null too. A cancellation and each other Error go through. */
internal fun <T : Any> PhotoRuntimeStorage.readStored(photoRun: PhotoRun, photoId: String, read: (File) -> T?): T? = try {
    photoRun.storedPath(photoId)
        ?.takeIf { MediaFileStore.photoAssetExists(mediaRoot, it) }
        ?.let { read(MediaFileStore.resolve(mediaRoot, it)) }
} catch (e: CancellationException) { throw e } catch (_: Exception) { null } catch (_: OutOfMemoryError) { null }
