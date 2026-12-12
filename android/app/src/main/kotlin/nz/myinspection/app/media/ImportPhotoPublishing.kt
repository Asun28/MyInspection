package nz.myinspection.app.media

import java.io.File
import nz.myinspection.core.media.StreamFileStager
import nz.myinspection.core.report.importing.commit.ImportPhotoPublisher

/**
 * Publishes the committer's staged import photos with the no-follow and no-overwrite rules of [MediaFileStore].
 * The committer passes a File, and only :core makes a StagedFile. This publisher therefore copies the file through
 * [StreamFileStager] into a sibling in the attempt directory, publishes the copy and deletes it. Recovery clears the
 * attempt directory if the process dies before that delete.
 */
object ImportPhotoPublishing : ImportPhotoPublisher {
    override fun publish(staged: File, mediaRoot: File, relPath: String) {
        // resolve throws on a parent alias before any directory, copy or move.
        MediaFileStore.resolve(mediaRoot, relPath).parentFile?.mkdirs()
        val copy = StreamFileStager.stage(staged) { output -> staged.inputStream().use { it.copyTo(output) } }
        StreamFileStager.useAndDiscard(copy) { MediaFileStore.publishStaged(copy, mediaRoot, relPath) }
    }
}
