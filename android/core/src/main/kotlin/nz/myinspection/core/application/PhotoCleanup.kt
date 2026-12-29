package nz.myinspection.core.application

import java.io.File
import nz.myinspection.core.media.OrphanFileDeleter
import nz.myinspection.core.media.PhotoOrphanCleanupReport
import nz.myinspection.core.media.PhotoOrphanCleanupRunner

/** One run of the photo cleanup worker. It takes the media root, so AppServices does not hold it for the screens. Blocking: call it off the main thread. */
fun interface PhotoCleanup {
    /** First calls [deleteLeftovers]. Then removes the photos of discarded drafts whose Undo window has ended, runs the orphan cleanup on the files under [mediaRoot] with the file adapters of the app, and returns the report of that run. While a backup or a restore needs the photo files, a run changes nothing and its decision is RETRY. */
    fun run(mediaRoot: File, deleter: OrphanFileDeleter, syncAssetParentDirectory: (File) -> Unit, deleteLeftovers: () -> Unit): PhotoOrphanCleanupReport
}

/** The photo cleanup on the one database of this assembly (TD10), so the worker needs no connection of its own. Only its draft step passes the write gate. */
fun ApplicationAssembly.photoCleanup(): PhotoCleanup = PhotoCleanup { mediaRoot, deleter, syncAssetParentDirectory, deleteLeftovers ->
    if (!photoFiles.tryAcquire()) PhotoOrphanCleanupReport.NOT_STARTED
    else try {
        deleteLeftovers() // It can wait for a photo save. No save waits for the photo files, and its record never waits at the gate.
        discardedDraftPhotos().removeEnded() // First, so the orphan cleanup of this run deletes the released files.
        PhotoOrphanCleanupRunner(database, mediaRoot, deleter, syncAssetParentDirectory).run()
    } finally { photoFiles.release() }
}
