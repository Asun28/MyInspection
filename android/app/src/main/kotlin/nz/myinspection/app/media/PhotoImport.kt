package nz.myinspection.app.media

import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import kotlin.coroutines.cancellation.CancellationException
import nz.myinspection.app.platform.*
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.PhotoTarget

/** One lock for each import and each camera photo of the process: see [PhotoImport] and [CameraPhotos]. */
internal val onePhoto = Any()

/** Deletes the copies of originals, with their place data, that an import left in [folder] when the app ended in its middle or a delete failed.
 * It takes the lock of an import, so the copy of a running import stays. It deletes only files directly in [folder], and follows no link.
 * A copy that cannot be deleted stays for the next call, and the log gets one entry without a name. Blocking: call it off the main thread. */
internal fun deleteImportCopies(folder: File, log: SafeLog = SafeLog.android(), delete: (root: File, name: String) -> Boolean = NoFollowLeafDeletion::delete): Unit = synchronized(onePhoto) {
    fun attempt(step: () -> Boolean) {
        val reason = try { if (step()) return else SafeLogReason.DELETE_FAILED } catch (_: Exception) { SafeLogReason.CLEANUP_FAILED } // no failed delete stops the start of the app
        log.record(SafeLogEvent(SafeLogOperation.IMPORT_TEMP_DELETE, reason))
    }
    folder.list()?.forEach { name -> attempt { delete(folder, name) } } ?: attempt { !folder.exists() } // File.list gives null for no folder and for one that it cannot read
}

/** Stores photos that the user chose, one at a time in the process, because the memory limit counts one photo. [tempDir] is for the copies of [ingest] and for nothing else. */
class PhotoImport internal constructor(private val tempDir: File, private val ingest: (source: InputStream, tempDir: File, photoId: String, PhotoTarget) -> PhotoIngestOutcome) {
    /** Stores a copy of the photo in [source] and closes [source]. [target] names the room, and an item by its stable id. Blocking: call it off the main thread.
     * It throws the failure of a file or a stream. A second call with the same photo is safe, because core records a photo once for its target. */
    fun save(source: InputStream, target: PhotoTarget): PhotoIngestOutcome = try {
        synchronized(onePhoto) {
            val photoId = Uuid7Generator().next()
            deleteImportCopies(tempDir)
            ingest(object : FilterInputStream(source) { override fun close() = Unit }, tempDir, photoId, target) // the pipeline hides a failure of the close behind an earlier one
        }
    } finally { try { source.close() } catch (e: CancellationException) { throw e } catch (_: Exception) { } catch (_: OutOfMemoryError) { } } // the photo was only read, so its close changes no answer
}
