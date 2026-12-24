package nz.myinspection.core.media

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.lang.management.ManagementFactory
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator

class PhotoOrphanCleanupRunnerTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: MyInspectionDatabase
    private lateinit var uuid: Uuid7Generator
    private lateinit var roomInstanceId: String
    private lateinit var inspectionId: String

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        database = MyInspectionDatabase(driver)
        uuid = Uuid7Generator()
        val propertyId = DbTestFixtures.insertProperty(database, uuid)
        val templateId = DbTestFixtures.insertTemplateVersion(database, uuid)
        inspectionId = DbTestFixtures.insertDraftInspection(database, uuid, propertyId, templateId)
        roomInstanceId = DbTestFixtures.insertRoomInstance(database, uuid, inspectionId)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `runner readopts an active exact pending photo and reports success`() = inTempDir { root ->
        val photoId = "pending-active"
        val relPath = "photos/property/inspection/$photoId.jpg"
        val asset = asset(root, relPath)
        PendingPhotoLease.acquire(asset).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        insertActive(photoId, relPath)

        val report = PhotoOrphanCleanupRunner(database, root, OrphanFileDeleter { false }, {}).run()

        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
        assertEquals(listOf(relPath), report.pending.readopted)
        assertEquals(CleanupResult(emptyList(), emptyList(), emptyList()), report.softDelete)
        assertTrue(asset.isFile, "an active exact DB row adopts the JPEG instead of deleting it")
        assertFalse(File(asset.parentFile, "$photoId.jpg.pending").exists())
    }

    @Test
    fun `runner keeps a pending JPEG that an active photo of another room names, on two passes`() = inTempDir { root ->
        val relPath = sharedPendingAsset(root)
        val calls = mutableListOf<String>()
        val deleter = OrphanFileDeleter { path -> calls += path; File(root, path).delete() }
        val runner = PhotoOrphanCleanupRunner(database, root, deleter, {})

        val first = runner.run()
        val second = runner.run()

        assertEquals(listOf(relPath), first.pending.readopted, "issue 605: photo-b still names the JPEG")
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, first.decision)
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, second.decision)
        assertEquals(emptyList(), calls, "no pass may try to delete a JPEG that an active photo names")
        assertEquals("evidence", File(root, relPath).readText())
        assertFalse(File(root, "$relPath.pending").exists())
    }

    @Test
    fun `runner readopts a shared JPEG behind a malformed marker, on two passes`() = inTempDir { root ->
        val relPath = sharedPendingAsset(root)
        File(root, "$relPath.pending").writeText("MIP1:N:0123")
        val runner = PhotoOrphanCleanupRunner(database, root, OrphanFileDeleter { error("deleted $it") }, {})

        val first = runner.run()
        val second = runner.run()

        assertEquals(listOf(relPath), first.pending.readopted, "the base rejected this marker and kept it")
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, first.decision)
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, second.decision)
        assertEquals("evidence", File(root, relPath).readText())
        assertFalse(File(root, "$relPath.pending").exists())
    }

    @Test
    fun `runner keeps a shared pending JPEG while the draft of its active photo is discarded`() = inTempDir { root ->
        val relPath = sharedPendingAsset(root)
        assertEquals(1L, database.inspectionQueries.discardDraft(DbTestFixtures.NOW + 2, inspectionId).value)

        val report = PhotoOrphanCleanupRunner(database, root, OrphanFileDeleter { error("deleted $it") }, {}).run()

        assertEquals(listOf(relPath), report.pending.readopted)
        assertEquals("evidence", File(root, relPath).readText())
    }

    @Test
    fun `runner still deletes a shared pending JPEG once no active photo names it`() = inTempDir { root ->
        val relPath = sharedPendingAsset(root)
        assertEquals(1L, database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 2, id = "photo-b").value)

        val report = PhotoOrphanCleanupRunner(
            database,
            root,
            OrphanFileDeleter { path -> File(root, path).delete() || !File(root, path).exists() },
            {},
        ).run()

        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
        assertEquals(listOf(relPath), report.pending.deleted)
        assertFalse(File(root, relPath).exists())
        assertFalse(File(root, "$relPath.pending").exists())
    }

    @Test
    fun `a soft-delete pass that starts between a reuse plan and its row keeps the reused JPEG`() = inTempDir { root ->
        val report = passDuringReuse(root, marker = false)

        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
        assertEquals(emptyList(), report.softDelete.deleted)
    }

    @Test
    fun `a pending pass that starts between a reuse plan and its row readopts the reused JPEG`() = inTempDir { root ->
        val report = passDuringReuse(root, marker = true)

        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
        assertEquals(listOf(REUSED), report.pending.readopted)
        assertFalse(File(root, "$REUSED.pending").exists())
    }

    @Test
    fun `runner maps a sidecar delete failure to retry`() = inTempDir { root ->
        val photoId = "pending-delete-fails"
        val relPath = "photos/property/inspection/$photoId.jpg"
        val asset = asset(root, relPath)
        val marker = File(asset.parentFile, "$photoId.jpg.pending")
        PendingPhotoLease.acquire(asset).closeAfter(PendingPhotoLeaseDisposition.RETAIN)

        val report = PhotoOrphanCleanupRunner(database, root, OrphanFileDeleter { false }, {}).run()

        assertEquals(PhotoOrphanCleanupDecision.RETRY, report.decision)
        assertEquals(listOf(FailedDeletion(relPath, cause = null)), report.pending.failed)
        assertTrue(asset.isFile)
        assertTrue(marker.isFile, "a failed delete must leave recovery state intact for the next worker run")
    }

    @Test
    fun `runner forwards JPEG delete durability before clearing the pending marker`() = inTempDir { root ->
        val photoId = "pending-delete-sync"
        val relPath = "photos/property/inspection/$photoId.jpg"
        val asset = asset(root, relPath)
        val marker = File(asset.parentFile, "$photoId.jpg.pending")
        PendingPhotoLease.acquire(asset).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        val events = mutableListOf<String>()

        val report = PhotoOrphanCleanupRunner(
            database,
            root,
            OrphanFileDeleter { path -> events += "delete"; File(root, path).delete() },
            { parent ->
                assertFalse(asset.exists())
                assertTrue(marker.isFile)
                assertEquals(asset.parentFile.canonicalFile, parent.canonicalFile)
                events += "sync"
            },
        ).run()

        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
        assertEquals(listOf("delete", "sync"), events)
        assertFalse(marker.exists())
    }

    @Test
    fun `runner keeps the pending marker when forwarded JPEG delete durability fails`() = inTempDir { root ->
        val photoId = "pending-delete-sync-fails"
        val relPath = "photos/property/inspection/$photoId.jpg"
        val asset = asset(root, relPath)
        val marker = File(asset.parentFile, "$photoId.jpg.pending")
        PendingPhotoLease.acquire(asset).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        val failure = IOException("runner JPEG parent fsync failed")

        val report = PhotoOrphanCleanupRunner(
            database,
            root,
            OrphanFileDeleter { path -> File(root, path).delete() },
            { throw failure },
        ).run()

        assertEquals(PhotoOrphanCleanupDecision.RETRY, report.decision)
        assertSame(failure, report.pending.failed.single().cause)
        assertFalse(asset.exists())
        assertTrue(marker.isFile)
    }

    @Test
    fun `runner maps unresolved marker cleanup to retry after deleting its unadopted JPEG`() = inTempDir { root ->
        val photoId = "pending-marker-delete-fails"
        val relPath = "photos/property/inspection/$photoId.jpg"
        val asset = asset(root, relPath)
        val marker = File(asset.parentFile, "$photoId.jpg.pending")
        val lease = PendingPhotoLease.acquire(asset)

        RandomAccessFile(marker, "rw").use {
            assertFalse(lease.closeAfter(PendingPhotoLeaseDisposition.RECORDED))
            val report = PhotoOrphanCleanupRunner(
                database,
                root,
                OrphanFileDeleter { path -> File(root, path).delete() || !File(root, path).exists() },
                {},
            ).run()

            assertEquals(PhotoOrphanCleanupDecision.RETRY, report.decision)
            assertEquals(listOf(FailedDeletion(relPath, cause = null)), report.pending.failed)
            assertFalse(asset.exists(), "the marker retry must not undo a successfully removed unadopted JPEG")
            assertTrue(marker.isFile)
            assertTrue(marker.length() > 0L, "delete failure must preserve the resolving handoff for a later worker")
        }
    }

    @Test
    fun `runner executes the existing orphan cleaner and maps rejected data to failure`() = inTempDir { root ->
        val corruptRelPath = "audio/property/inspection/not-a-photo.m4a"
        val photoId = "soft-deleted-corrupt"
        insertActive(photoId, corruptRelPath)
        database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 1, id = photoId)
        val calls = mutableListOf<String>()

        val report = PhotoOrphanCleanupRunner(
            database,
            root,
            OrphanFileDeleter { path -> calls += path; true },
            {},
        ).run()

        assertEquals(PhotoOrphanCleanupDecision.FAILURE, report.decision)
        assertEquals(listOf(corruptRelPath), report.softDelete.rejected)
        assertEquals(CleanupResult(emptyList(), emptyList(), emptyList()), report.pending)
        assertTrue(calls.isEmpty(), "the existing cleaner must keep rejecting malformed stored paths")
    }

    @Test
    fun `runner maps a rejected pending sidecar to failure without any rejected soft-delete row`() = inTempDir { root ->
        val directory = File(root, "photos/property/inspection").also { assertTrue(it.mkdirs()) }
        File(directory, " .jpg.pending").writeText("")
        val calls = mutableListOf<String>()

        val report = PhotoOrphanCleanupRunner(
            database,
            root,
            OrphanFileDeleter { path -> calls += path; true },
            {},
        ).run()

        assertEquals(PhotoOrphanCleanupDecision.FAILURE, report.decision)
        assertEquals(listOf("photos/property/inspection/ .jpg.pending"), report.pending.rejected)
        assertEquals(CleanupResult(emptyList(), emptyList(), emptyList()), report.softDelete)
        assertTrue(calls.isEmpty(), "pending rejection alone must fail closed before any deletion")
    }

    @Test
    fun `runner report and issue projection keep pending and soft-delete rejections distinct`() = inTempDir { root ->
        val pendingPath = "photos/property/inspection/ .jpg.pending"
        File(root, pendingPath).also {
            assertTrue(it.parentFile!!.mkdirs())
            it.writeText("")
        }
        val softDeletePath = "audio/property/inspection/not-a-photo.m4a"
        val photoId = "soft-deleted-observable"
        insertActive(photoId, softDeletePath)
        database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 1, id = photoId)

        val report = PhotoOrphanCleanupRunner(database, root, OrphanFileDeleter { true }, {}).run()

        assertEquals(PhotoOrphanCleanupDecision.FAILURE, report.decision)
        assertEquals(listOf(pendingPath), report.pending.rejected)
        assertEquals(listOf(softDeletePath), report.softDelete.rejected)
        assertEquals(
            listOf(
                PhotoOrphanCleanupIssue(
                    result = PhotoOrphanCleanupIssueResult.REJECTED,
                    bucket = PhotoOrphanCleanupBucket.PENDING,
                    path = pendingPath,
                    cause = null,
                ),
                PhotoOrphanCleanupIssue(
                    result = PhotoOrphanCleanupIssueResult.REJECTED,
                    bucket = PhotoOrphanCleanupBucket.SOFT_DELETE,
                    path = softDeletePath,
                    cause = null,
                ),
            ),
            report.issues(),
        )
    }

    @Test
    fun `report issue projection retains each failed path and cause without collapsing buckets`() {
        val pendingCause = IOException("pending marker locked")
        val softDeleteCause = SecurityException("soft-delete asset denied")
        val pendingPath = "photos/property/inspection/pending.jpg"
        val softDeletePath = "photos/property/inspection/soft-delete.jpg"

        val report = PhotoOrphanCleanupReport.from(
            pending = CleanupResult(
                deleted = emptyList(),
                failed = listOf(FailedDeletion(pendingPath, pendingCause)),
                rejected = emptyList(),
            ),
            softDelete = CleanupResult(
                deleted = emptyList(),
                failed = listOf(FailedDeletion(softDeletePath, softDeleteCause)),
                rejected = emptyList(),
            ),
        )

        assertEquals(PhotoOrphanCleanupDecision.RETRY, report.decision)
        val issues = report.issues()
        assertEquals(2, issues.size)
        assertEquals(PhotoOrphanCleanupIssueResult.FAILED, issues[0].result)
        assertEquals(PhotoOrphanCleanupBucket.PENDING, issues[0].bucket)
        assertEquals(pendingPath, issues[0].path)
        assertSame(pendingCause, issues[0].cause)
        assertEquals(PhotoOrphanCleanupIssueResult.FAILED, issues[1].result)
        assertEquals(PhotoOrphanCleanupBucket.SOFT_DELETE, issues[1].bucket)
        assertEquals(softDeletePath, issues[1].path)
        assertSame(softDeleteCause, issues[1].cause)
    }

    @Test
    fun copyIsAsPrivateAsTheConstructor() {
        // from() builds the report of each pass, so its decision always matches the two results, and NOT_STARTED has none; a public
        // copy() would let a caller pair any decision with any results.
        val publicCopies = PhotoOrphanCleanupReport::class.java.declaredMethods
            .filter { it.name == "copy" || it.name == "copy\$default" }
            .filter { java.lang.reflect.Modifier.isPublic(it.modifiers) }
            .map { it.toGenericString() }
        assertEquals(emptyList(), publicCopies)
    }

    @Test
    fun `report fails closed when a retryable primary retains an unknown suppressed cleanup error`() {
        val primary = IOException("marker filesystem unavailable")
        primary.addSuppressed(IllegalStateException("lease close contract violated"))

        val report = PhotoOrphanCleanupReport.from(
            pending = CleanupResult(
                deleted = emptyList(),
                failed = listOf(FailedDeletion("photos/property/inspection/photo.jpg", primary)),
                rejected = emptyList(),
            ),
            softDelete = CleanupResult(emptyList(), emptyList(), emptyList()),
        )

        assertEquals(PhotoOrphanCleanupDecision.FAILURE, report.decision)
        assertSame(primary, report.pending.failed.single().cause)
        val issue = report.issues().single()
        assertEquals(PhotoOrphanCleanupBucket.PENDING, issue.bucket)
        assertEquals(PhotoOrphanCleanupIssueResult.FAILED, issue.result)
        assertEquals("photos/property/inspection/photo.jpg", issue.path)
        assertSame(primary, issue.cause)
    }

    /** photo-a keeps its marker after its commit; photo-b in another room reuses its JPEG; then photo-a is removed. */
    private fun sharedPendingAsset(root: File): String {
        val relPath = "photos/property/inspection/photo-a.jpg"
        PendingPhotoLease.acquire(asset(root, relPath)).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        insertActive("photo-a", relPath, hash = "same")
        val kitchen = DbTestFixtures.insertRoomInstance(database, uuid, inspectionId, roomKey = "KITCHEN")
        insertActive("photo-b", relPath, room = kitchen, hash = "same")
        assertEquals(1L, database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 1, id = "photo-a").value)
        return relPath
    }

    /** Issue 620: photo-b plans a reuse of the JPEG of photo-a, photo-a is removed, and a pass starts before the row. */
    private fun passDuringReuse(root: File, marker: Boolean): PhotoOrphanCleanupReport {
        val jpeg = asset(root, REUSED)
        if (marker) PendingPhotoLease.acquire(jpeg).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        insertActive("photo-a", REUSED, hash = "same")
        val kitchen = DbTestFixtures.insertRoomInstance(database, uuid, inspectionId, roomKey = "KITCHEN")
        val pass = FutureTask { PhotoOrphanCleanupRunner(database, root, { File(root, it).delete() }, {}).run() }
        val thread = Thread(pass).apply { isDaemon = true }
        try {
            VerifiedAssetWorkflow.encodeStagePublishRecord(
                target = File(root, "staged.jpg"),
                input = Unit,
                encoder = { _, output -> output.write(1) },
                plan = {
                    assertEquals(1L, database.photoQueries.softDelete(deleted_at = DbTestFixtures.NOW + 1, id = "photo-a").value)
                    thread.start()
                    awaitLockWait(thread)
                    PhotoIngestPlan.ReuseExistingAsset(REUSED, "hash-same")
                },
                shouldPublish = { false },
                publish = { _, _ -> error("a reuse publishes nothing") },
                record = { PhotoAssociationRecorder(database).record(it, "photo-b", PhotoTarget(kitchen), PhotoSource.CAMERA, null) { false } },
            )
        } finally { thread.join(10_000) }
        val report = pass.get(0, TimeUnit.SECONDS)
        assertTrue(jpeg.isFile, "issue 620: no pass may delete a JPEG between a reuse plan and its row")
        assertEquals(REUSED, database.photoQueries.selectById("photo-b").executeAsOne().rel_path)
        return report
    }

    private fun awaitLockWait(pass: Thread) {
        val deadline = System.nanoTime() + 10_000_000_000
        while (ManagementFactory.getThreadMXBean().getThreadInfo(pass.id)?.lockInfo?.identityHashCode != System.identityHashCode(PhotoAssetLock.monitor)) {
            assertTrue(pass.isAlive && System.nanoTime() < deadline, "issue 620: the pass must wait on PhotoAssetLock while a reuse is planned")
            Thread.sleep(1)
        }
    }

    private fun insertActive(photoId: String, relPath: String, room: String = roomInstanceId, hash: String = photoId) {
        database.photoQueries.insert(
            id = photoId,
            inspection_item_id = null,
            room_instance_id = room,
            rel_path = relPath,
            content_hash = "hash-$hash",
            exif_time_ms = null,
            source = "CAMERA",
            privacy_flag = 0,
            created_at = DbTestFixtures.NOW,
            updated_at = DbTestFixtures.NOW,
        )
    }

    private fun asset(root: File, relPath: String): File = File(root, relPath).also {
        assertTrue(it.parentFile!!.mkdirs())
        it.writeText("evidence")
    }

    private fun inTempDir(block: (File) -> Unit) {
        val root = kotlin.io.path.createTempDirectory("td14-runner-").toFile()
        try {
            block(root)
        } finally {
            root.deleteRecursively()
        }
    }
}

private const val REUSED = "photos/property/inspection/photo-a.jpg"
