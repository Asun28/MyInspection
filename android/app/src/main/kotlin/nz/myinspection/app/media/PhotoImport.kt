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

/** Not built yet: it deletes and logs nothing. */
@Suppress("UNUSED_PARAMETER")
internal fun deleteImportCopies(folder: File, log: SafeLog = SafeLog.android(), delete: (root: File, name: String) -> Boolean = { _, _ -> false }) = Unit

/** Stores photos that the user chose, one at a time in the process, because the memory limit counts one photo. [tempDir] is for the copies of [ingest] and for nothing else. */
class PhotoImport internal constructor(private val tempDir: File, private val ingest: (source: InputStream, tempDir: File, photoId: String, PhotoTarget) -> PhotoIngestOutcome) {
    /** Stores a copy of the photo in [source] and closes [source]. [target] names the room, and an item by its stable id. Blocking: call it off the main thread.
     * It throws the failure of a file or a stream. A second call with the same photo is safe, because core records a photo once for its target. */
    fun save(source: InputStream, target: PhotoTarget): PhotoIngestOutcome = try {
        synchronized(onePhoto) {
            val photoId = Uuid7Generator().next()
            // Android can end the app during an import. Then the copy of the original, with its place data, is still here.
            tempDir.listFiles()?.forEach { left -> PhotoImportPipeline.cleanupImportTemp(left, photoId, null, MediaFileStore::deleteIfPresent, SafeLog.android()) }
            ingest(object : FilterInputStream(source) { override fun close() = Unit }, tempDir, photoId, target) // the pipeline hides a failure of the close behind an earlier one
        }
    } finally { try { source.close() } catch (e: CancellationException) { throw e } catch (_: Exception) { } catch (_: OutOfMemoryError) { } } // the photo was only read, so its close changes no answer
}
