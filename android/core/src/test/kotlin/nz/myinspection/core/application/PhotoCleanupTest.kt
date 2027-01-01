package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.OrphanFileDeleter
import nz.myinspection.core.media.PendingPhotoLease
import nz.myinspection.core.media.PendingPhotoLeaseDisposition
import nz.myinspection.core.media.PhotoOrphanCleanupDecision

/** The photo cleanup of the assembly on real SQLite and real files, in a media root of its own under the temp folder. */
class PhotoCleanupTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var db: MyInspectionDatabase
    private lateinit var template: String
    private lateinit var root: File
    private val uuid = Uuid7Generator()
    private val deleted = mutableListOf<String>()
    private val synced = mutableListOf<File>()

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val ready = ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        db = assembly.database
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        root = createTempDirectory("photo-cleanup-").toFile()
        deleted.clear()
        synced.clear()
    }

    @AfterTest fun tearDown() {
        driver.close()
        root.deleteRecursively()
    }

    private class DraftPhoto(val id: String, val path: String, val inspectionId: String)

    /** A room photo with its JPEG, in a new draft of a new property. With [shared] it names that path. */
    private fun draftPhoto(shared: String? = null): DraftPhoto {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val draft = InspectionRepository(db, uuid, ClockMs { NOW }).createInspection("ROUTINE", property, null, template, NOW)
        val id = uuid.next()
        val path = shared ?: MediaPaths.photoRelPath(property, draft.inspectionId, id)
        db.photoQueries.insert(id = id, inspection_item_id = null, room_instance_id = draft.roomInstanceIds[0], rel_path = path,
            content_hash = "hash-$id", exif_time_ms = NOW, source = "CAMERA", privacy_flag = 0, created_at = NOW, updated_at = NOW)
        jpeg(path)
        return DraftPhoto(id, path, draft.inspectionId)
    }

    private fun discard(photo: DraftPhoto) = assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(photo.inspectionId))

    private fun jpeg(path: String): File = File(root, path).apply { checkNotNull(parentFile).mkdirs(); writeText(path) }

    /** The deleter records each path and deletes its file; the sync records each directory. */
    private fun run() = assembly.photoCleanup().run(root, OrphanFileDeleter { deleted += it; File(root, it).delete() }, { synced += it.canonicalFile }) {}

    /** The path and the content of each JPEG under the media root. */
    private fun jpegs(): Map<String, String> =
        root.walk().filter { it.extension == "jpg" }.associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

    @Test fun `a run on the database of the assembly deletes the file of a soft-deleted photo and keeps the file of an active one`() {
        val gone = draftPhoto().also { db.photoQueries.softDelete(deleted_at = NOW + 1, id = it.id) }
        val active = draftPhoto()
        assertEquals(setOf(gone.path, active.path), jpegs().keys)
        val report = run()
        assertEquals(mapOf(active.path to active.path), jpegs())
        assertEquals(listOf(gone.path), deleted)
        assertEquals(listOf(gone.path), report.softDelete.deleted)
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
    }

    @Test fun `a run deletes a pending JPEG that no photo row names, and syncs its directory through the given function`() {
        val asset = jpeg("photos/p/i/pending.jpg")
        PendingPhotoLease.acquire(asset).closeAfter(PendingPhotoLeaseDisposition.RETAIN)
        val report = run()
        assertEquals(emptyMap(), jpegs())
        assertEquals(listOf("photos/p/i/pending.jpg"), deleted)
        assertEquals(listOf(checkNotNull(asset.parentFile).canonicalFile), synced)
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, report.decision)
    }

    @Test fun `a run deletes the JPEG of a discarded draft whose window ended and keeps the JPEG of the open window`() {
        val (ended, open) = List(2) { draftPhoto().also(::discard) }
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, run().decision)
        assertEquals(mapOf(open.path to open.path), jpegs())
        assertEquals(listOf(ended.path), deleted)
    }

    @Test fun `a run keeps the JPEG of an ended draft that an active photo of another draft names`() {
        val ended = draftPhoto().also(::discard)
        val sharing = draftPhoto(shared = ended.path)
        val open = draftPhoto().also(::discard)
        run()
        assertEquals(listOf(false, true), listOf(ended, sharing).map { db.photoQueries.selectById(it.id).executeAsOne().deleted_at == null })
        assertEquals(setOf(ended.path, open.path), jpegs().keys)
    }

    @Test fun `a run keeps the photo and the JPEG of a finalized inspection`() {
        val final = draftPhoto().also { CaptureTestFixtures.finalize(db, it.inspectionId) }
        val (ended, open) = List(2) { draftPhoto().also(::discard) }
        run()
        assertEquals(null, db.photoQueries.selectById(final.id).executeAsOne().deleted_at)
        assertEquals(setOf(final.path, open.path), jpegs().keys)
        assertEquals(listOf(ended.path), deleted)
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
