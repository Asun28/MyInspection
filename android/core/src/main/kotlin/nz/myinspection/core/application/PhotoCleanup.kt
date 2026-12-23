package nz.myinspection.core.application

import java.io.File
import nz.myinspection.core.media.OrphanFileDeleter
import nz.myinspection.core.media.PhotoOrphanCleanupReport
import nz.myinspection.core.media.PhotoOrphanCleanupRunner

/** One run of the photo cleanup worker. It takes the media root, so AppServices does not hold it for the screens. Blocking: call it off the main thread. */
fun interface PhotoCleanup {
    /** Runs the orphan cleanup on the files under [mediaRoot] with the file adapters of the app, and returns the report of that run. */
    fun run(mediaRoot: File, deleter: OrphanFileDeleter, syncAssetParentDirectory: (File) -> Unit): PhotoOrphanCleanupReport
}

/** The photo cleanup on the one database of this assembly (TD10), so the worker needs no connection of its own. It does not pass the write gate. */
fun ApplicationAssembly.photoCleanup(): PhotoCleanup = PhotoCleanup { mediaRoot, deleter, syncAssetParentDirectory ->
    PhotoOrphanCleanupRunner(database, mediaRoot, deleter, syncAssetParentDirectory).run()
}
