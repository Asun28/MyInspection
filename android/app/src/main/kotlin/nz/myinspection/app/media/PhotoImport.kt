package nz.myinspection.app.media

import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import kotlin.coroutines.cancellation.CancellationException
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.PhotoTarget

/** One lock for each import and each camera photo of the process: see [PhotoImport] and [CameraPhotos]. */
internal val onePhoto = Any()

/** A photo is only read, so a failure of its close changes no answer. */
private class ReadOnly(source: InputStream) : FilterInputStream(source) {
    override fun close() = try { super.close() } catch (e: CancellationException) { throw e } catch (_: Exception) { } catch (_: OutOfMemoryError) { }
}

/** Stores photos that the user chose, one at a time in the process, because the memory limit counts one photo. [tempDir] is for the copies of [ingest] and for nothing else. */
class PhotoImport internal constructor(private val tempDir: File, private val ingest: (source: InputStream, tempDir: File, photoId: String, PhotoTarget) -> PhotoIngestOutcome) {
    /** Stores a copy of the photo in [source] and closes [source]. [target] names the room, and an item by its stable id. Blocking: call it off the main thread.
     * It throws the failure of a file or a stream. A second call with the same photo is safe, because core records a photo once for its target. */
    fun save(source: InputStream, target: PhotoTarget): PhotoIngestOutcome = ReadOnly(source).let { photo -> try {
        synchronized(onePhoto) {
            val photoId = Uuid7Generator().next()
            // Android can end the app during an import. Then the copy of the original, with its place data, is still here.
            tempDir.listFiles()?.forEach { left -> PhotoImportPipeline.cleanupImportTemp(left, photoId, null, MediaFileStore::deleteIfPresent, SafeLog.android()) }
            ingest(photo, tempDir, photoId, target)
        }
    } finally { photo.close() } } // not use: it hides a cancellation of the close behind an earlier failure
}
