package nz.myinspection.core.media

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Android has no JVM runtime here, so this is a narrow source guard around the already-executable core lifecycle. */
class PhotoOrphanCleanupWiringTest {
    @Test
    fun `both ingest adapters acquire the sidecar after planning before publish and resolve it after recording`() {
        val media = appMedia()
        val camera = Files.readString(media.resolve("CameraPhotoIngestPipeline.kt"))
        val imported = Files.readString(media.resolve("PhotoImportPipeline.kt"))
        val lease = Files.readString(media.resolve("PhotoIngestPendingLease.kt"))
        val coreLease = Files.readString(
            androidRoot().resolve("core/src/main/kotlin/nz/myinspection/core/media/PendingPhotoLease.kt"),
        )

        assertLeaseIsWired(camera, "camera")
        assertLeaseIsWired(imported, "import")
        assertTrue(
            Files.readString(media.resolve("ImportPhotoPublishing.kt")).contains("publish(staged, mediaRoot, relPath, PhotoDirectoryDurability::sync)"),
            "issue 704: the report import publisher must sync the photo directory by default",
        )
        assertTrue(
            lease.contains("private var disposition = PendingPhotoLeaseDisposition.RETAIN") && lease.contains("if (!closeAction(disposition))"),
            "issue 704: a lease closed without finish passes RETAIN, so cleanup can delete the unrecorded JPEG",
        )
        assertTrue(
            lease.contains("is PhotoIngestOutcome.Recorded -> PendingPhotoLeaseDisposition.RECORDED"),
            "only a recorded association may clear its sidecar",
        )
        assertTrue(
            lease.contains("is PhotoIngestOutcome.RejectedByGuard -> if (!result.orphanedFileRemains)"),
            "a guard rejection may clear its sidecar only after compensation removed the JPEG",
        )
        assertTrue(
            lease.contains("lease.closeAfterAssetDeletion(disposition)"),
            "the adapter must release and resolve the real durable lease, not a memory-only flag",
        )
        assertInOrder(
            lease,
            "PendingPhotoLease.acquire(",
            "checkNotNull(mediaRoot.parentFile)",
            "PhotoDirectoryDurability::sync",
        )
        assertInOrder(
            lease,
            "lease.closeAfterAssetDeletion(disposition)",
            "PhotoDirectoryDurability.sync(targetParent)",
        )
        assertTrue(
            lease.contains("is PhotoIngestOutcome.RejectedByGuard -> if (!result.orphanedFileRemains)"),
            "only a compensated JPEG delete may select the durable deletion close path",
        )
        assertFalse(
            lease.contains("check(isExpectedEnvironmentFailure(failure))"),
            "post-record cleanup logging must not turn an unknown cleanup failure into an ingest failure",
        )
        assertInOrder(
            coreLease,
            "durabilityRoot: File,",
            "syncParentDirectory: (File) -> Unit",
            "acquireWithDurability(",
            "forceMarker = { channel -> channel.force(true) }",
        )
        assertTrue(
            coreLease.contains("FileChannel.open(path, READ, WRITE, CREATE_NEW, NOFOLLOW_LINKS)"),
            "marker creation must stay atomic and refuse a link leaf",
        )
        assertTrue(
            coreLease.contains("FileChannel.open(marker.toPath(), READ, NOFOLLOW_LINKS)"),
            "scan and delete verification must reopen marker paths without following links",
        )
        assertTrue(
            lease.contains("override fun onCompletedCleanupFailure(failure: Throwable)"),
            "a post-record lease close error must be logged without replacing the recorded outcome",
        )
    }

    @Test
    fun `worker uses internal runtime storage and the process database, and scheduler keeps one constrained daily job`() {
        val app = androidRoot().resolve("app/src/main/kotlin/nz/myinspection/app")
        val media = app.resolve("media")
        val runtimeStorage = Files.readString(media.resolve("PhotoRuntimeStorage.kt"))
        val worker = Files.readString(media.resolve("PhotoOrphanCleanupWorker.kt"))
        val composition = Files.readString(app.resolve("platform/composition/AppComposition.kt"))
        val directoryDurability = Files.readString(media.resolve("PhotoDirectoryDurability.kt"))
        val cleanupExecutor = Files.readString(media.resolve("PhotoAssetCleanupExecutor.kt"))
        val noFollowDeletion = Files.readString(
            androidRoot().resolve("core/src/main/kotlin/nz/myinspection/core/media/NoFollowLeafDeletion.kt"),
        )
        val scheduler = Files.readString(media.resolve("PhotoOrphanCleanupScheduler.kt"))
        val main = Files.readString(app.resolve("MainActivity.kt"))

        assertTrue(runtimeStorage.contains("File(context.filesDir, \"media\")"), "cleanup storage must stay internal")
        assertTrue(runtimeStorage.contains("const val DATABASE_NAME = \"myinspection.db\""))
        assertTrue(
            composition.contains("appDatabaseDriver(app, PhotoRuntimeStorage.DATABASE_NAME)"),
            "the process database must use the single runtime storage database name",
        )
        assertTrue(composition.contains("backupRun(app, it, app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME))"), "a backup must copy the database that the app opened")
        assertTrue(composition.contains("restoreRun(app, it, app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME))"), "a restore must replace the database that the app opened")
        assertTrue(composition.contains("= forProcess({ PhotoRuntimeStorage.from(context).clearImportCopies() }) { compose(context) }"), "issue 952: the first Ready of the process deletes the copies of originals")
        assertInOrder(composition, "RestoreSwapTask {", "restoreSwap(AndroidAppStorageEnvironment(app), app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME), PhotoRuntimeStorage.from(app).mediaRoot,",
            "PhotoDirectoryDurability::sync) { file -> appDatabaseDriver(app, file.path) }", "recovery: List<StartupRecoveryTask> = startupRecovery(context.applicationContext)",
            "compose(recovery, { MyInspectionDatabase(driver()) }")
        // Issue 710: the callback sets the journal mode. Issue 947: BEGIN and END go to the database that the raw driver opened, and that driver stays inside.
        assertInOrder(Files.readString(app.resolve("platform/composition/AppDatabaseDriver.kt")), "fun appDatabaseDriver(context: Context, name: String): SqlDriver {",
            "val callback = JournalModeCallback()", "AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name, callback = callback)", "return BeginFirstDriver(raw) { raw.executeQuery(", "callback.opened }", "override fun onOpen(db: SupportSQLiteDatabase) { opened = db }")
        assertFalse(worker.contains("AndroidSqliteDriver"), "the worker must open no driver of its own")
        assertFalse(worker.contains("MyInspectionDatabase"), "the worker gets the photo cleanup use case, not the database")
        assertInOrder(
            worker,
            "AppComposition.forProcess(applicationContext)",
            "PhotoRuntimeStorage.from(applicationContext)",
            "PhotoAssetCleanupExecutor(storage.mediaRoot)",
            "ready.photoCleanup.run(",
            "syncAssetParentDirectory = PhotoDirectoryDurability::sync",
            "PhotoOrphanCleanupExecution.run(",
        )
        val call = worker.lines().map { it.trim() }.dropWhile { it != "ready.photoCleanup.run(" }.take(3)
        assertTrue(call == listOf("ready.photoCleanup.run(", "storage.mediaRoot,", "deleter,"), "the cleanup must run on the runtime media root: $call")
        assertInOrder(
            directoryDurability,
            "Os.open(directory.path, OsConstants.O_RDONLY, 0)",
            "Os.fsync(descriptor)",
            "Os.close(descriptor)",
        )
        assertTrue(
            directoryDurability.contains("activeFailure.addSuppressed(mappedCloseFailure)"),
            "directory descriptor close must stay suppressed beneath an fsync primary",
        )
        assertTrue(worker.contains("retryable = ::isRetryableEnvironmentFailure"))
        assertTrue(
            worker.contains("isRetryablePhotoOrphanSqliteFailure(classifySqliteFailure(failure))"),
            "the Android adapter must delegate its exact SQLite subtype mapping to the executable core classifier",
        )
        assertInOrder(
            worker,
            "private fun classifySqliteFailure",
            "is SQLiteDatabaseLockedException -> PhotoOrphanSqliteFailureKind.DATABASE_LOCKED",
            "is SQLiteTableLockedException -> PhotoOrphanSqliteFailureKind.TABLE_LOCKED",
            "is SQLiteDiskIOException -> PhotoOrphanSqliteFailureKind.DISK_IO",
            "is SQLiteCantOpenDatabaseException -> PhotoOrphanSqliteFailureKind.CANT_OPEN",
            "else -> PhotoOrphanSqliteFailureKind.OTHER",
        )
        assertTrue(cleanupExecutor.contains("override fun deleteNoFollow(relPath: String): Boolean"))
        assertTrue(
            cleanupExecutor.contains("NoFollowLeafDeletion.delete(mediaRoot, relPath)"),
            "the Android adapter must use the executable no-follow parent and leaf boundary",
        )
        assertTrue(noFollowDeletion.contains("Files.readAttributes(path, BasicFileAttributes::class.java, NOFOLLOW_LINKS)"))
        assertTrue(noFollowDeletion.contains("Files.deleteIfExists(boundary)"), "only the validated leaf entry may be deleted")
        assertFalse(
            noFollowDeletion.contains("Path.of("),
            "the core helper ships to minSdk 26 and must not reference the Java 11 static Path factory",
        )
        assertTrue(worker.contains("PhotoOrphanCleanupDecision.RETRY -> Result.retry()"))
        assertTrue(worker.contains("PhotoOrphanCleanupDecision.FAILURE -> Result.failure()"))
        assertTrue(worker.contains("execution.failure"), "the app adapter must retain core primary/suppressed failure evidence")
        assertInOrder(
            worker,
            "val execution =",
            "reportFailures(",
            "cleanupReport?.issues().orEmpty()",
            "execution,",
            "id.toString()",
            "runAttemptCount,",
            "return when (execution.decision)",
        )
        assertInOrder(worker, "ready.photoCleanup.run(", ") { isClear = storage.clearLeftovers() }", ".decision.let { if (isClear || it != PhotoOrphanCleanupDecision.SUCCESS) it else PhotoOrphanCleanupDecision.RETRY }", "retryable = ")
        assertInOrder(worker, "private data class CleanupResources", "override fun close() = Unit")
        assertTrue(scheduler.contains("PeriodicWorkRequestBuilder<PhotoOrphanCleanupWorker>(24, TimeUnit.HOURS)"))
        assertTrue(scheduler.contains("setRequiresStorageNotLow(true)"))
        assertTrue(scheduler.contains("ExistingPeriodicWorkPolicy.KEEP"))
        assertTrue(scheduler.contains("enqueueUniquePeriodicWork(UNIQUE_WORK_NAME"))
        assertTrue(main.contains("PhotoOrphanCleanupScheduler.schedule(this)"), "app startup must install the durable cleanup schedule")
    }

    private fun assertLeaseIsWired(source: String, pipeline: String) {
        assertInOrder(
            source,
            "plan =",
            "publicationLease =",
            "PhotoIngestPendingLease.acquire",
            "publish =",
            "syncPublishedParent = PhotoDirectoryDurability::sync,",
            "record =",
        )
        assertTrue(source.contains("PhotoIngestPlan.WriteNewAsset"), "$pipeline must skip sidecars for reused assets")
        assertTrue(
            source.contains("PhotoIngestPendingLease.acquire(targetFile, photoId, mediaRoot)"),
            "$pipeline must give the lease the existing durability-root boundary",
        )
    }

    private fun assertInOrder(source: String, vararg fragments: String) {
        var previous = -1
        for (fragment in fragments) {
            val current = source.indexOf(fragment, startIndex = previous + 1)
            assertTrue(current > previous, "expected `$fragment` after the previous lifecycle boundary")
            previous = current
        }
    }

    private fun appMedia(): Path = androidRoot().resolve("app/src/main/kotlin/nz/myinspection/app/media")

    private fun androidRoot(): Path =
        generateSequence(Path.of(System.getProperty("user.dir")).toAbsolutePath()) { it.parent }
            .firstOrNull { Files.isDirectory(it.resolve("app/src/main/kotlin/nz/myinspection/app/media")) }
            ?: error("could not locate Android app sources from ${System.getProperty("user.dir")}")
}
