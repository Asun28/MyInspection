package nz.myinspection.core.media

/**
 * The one process lock of the photo file lifecycle (issue #620). The app declares no android:process, so the cleanup worker runs in the app process.
 * [VerifiedAssetWorkflow] holds it from its plan read to its lease close, and the reuse branch of PhotoImportPipeline from its candidate lookup to its row insert.
 * [OrphanedAssetCleanup] holds it from the recheck of each path to its delete, and [PendingPhotoAssetCleanup] from the liveness check of each marker to its delete.
 */
object PhotoAssetLock {
    @PublishedApi internal val monitor = Any()
    inline fun <T> withLock(block: () -> T): T = synchronized(monitor, block)
}
