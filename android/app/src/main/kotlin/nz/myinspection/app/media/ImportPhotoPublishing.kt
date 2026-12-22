package nz.myinspection.app.media

import java.io.File
import nz.myinspection.core.media.StreamFileStager
import nz.myinspection.core.report.importing.commit.ImportPhotoPublisher

/**
 * Publishes the committer's staged import photos with the no-follow and no-overwrite rules of [MediaFileStore].
 * The committer passes a File, and only :core makes a StagedFile. This publisher therefore copies the file through
 * [StreamFileStager] into a sibling in the attempt directory, publishes the copy and deletes it. Recovery clears the
 * attempt directory if the process dies before that delete. After the move, the publisher syncs each directory from
 * the photo's parent up to the parent of the media root. The committer writes its rows only after each sync returns
 * (issue 704). No pending lease synced that chain, and the inspection directory is new.
 */
object ImportPhotoPublishing : ImportPhotoPublisher {
    override fun publish(staged: File, mediaRoot: File, relPath: String) =
        publish(staged, mediaRoot, relPath, PhotoDirectoryDurability::sync)

    internal fun publish(staged: File, mediaRoot: File, relPath: String, syncDirectory: (File) -> Unit) {
        // resolve throws on a parent alias before any directory, copy or move.
        MediaFileStore.resolve(mediaRoot, relPath).parentFile?.mkdirs()
        val copy = StreamFileStager.stage(staged) { output -> staged.inputStream().use { it.copyTo(output) } }
        val published = StreamFileStager.useAndDiscard(copy) { MediaFileStore.publishStaged(copy, mediaRoot, relPath) }
        val durableRoot = checkNotNull(mediaRoot.canonicalFile.parentFile)
        generateSequence(published.parentFile) { if (it == durableRoot) null else it.parentFile }.forEach(syncDirectory)
    }
}
