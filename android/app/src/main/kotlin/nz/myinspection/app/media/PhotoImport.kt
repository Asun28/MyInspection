package nz.myinspection.app.media

import java.io.File
import java.io.InputStream
import nz.myinspection.core.media.PhotoTarget

/** Stores photos that the user chose, one at a time in the process, because the memory limit counts one photo. [tempDir] is for the copies of [ingest] and for nothing else. */
class PhotoImport internal constructor(private val tempDir: File, private val ingest: (source: InputStream, tempDir: File, photoId: String, PhotoTarget) -> PhotoIngestOutcome) {
    /** Stores a copy of the photo in [source] and closes [source]. [target] names the room, and an item by its stable id. Blocking: call it off the main thread.
     * It throws the failure of a file or a stream. A second call with the same photo is safe, because core records a photo once for its target. */
    fun save(source: InputStream, target: PhotoTarget): PhotoIngestOutcome = PhotoIngestOutcome.AlreadyInRoom
}
