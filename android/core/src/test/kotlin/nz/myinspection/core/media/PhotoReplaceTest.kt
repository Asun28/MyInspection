package nz.myinspection.core.media

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.CreatedInspection
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs

/** Retake: the new photo takes the target of the old one, and the old one is removed in the same transaction. */
class PhotoReplaceTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var recorder: PhotoAssociationRecorder
    private lateinit var repo: InspectionRepository
    private lateinit var created: CreatedInspection
    private lateinit var property: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        recorder = PhotoAssociationRecorder(db, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        repo = InspectionRepository(db, uuid, ClockMs { NOW })
        created = repo.createInspection("ROUTINE", property, null, template, NOW)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun path(photoId: String) = MediaPaths.photoRelPath(property, created.inspectionId, photoId)

    private fun plan(photoId: String) = PhotoIngestPlan.WriteNewAsset(path(photoId), "hash-$photoId")

    private fun record(photoId: String, target: PhotoTarget, plan: PhotoIngestPlan = plan(photoId)) =
        recorder.record(plan, photoId, target, PhotoSource.CAMERA, null, NewAssetDiscard { true })

    private fun replace(old: String, new: String, plan: PhotoIngestPlan = plan(new), discard: NewAssetDiscard = NewAssetDiscard { true }) =
        PhotoReplacer(db, recorder, ClockMs { NOW + 5 }).replace(old, plan, new, PhotoSource.CAMERA, null, discard)

    private fun row(photoId: String) = db.photoQueries.selectById(photoId).executeAsOneOrNull()

    @Test fun `a room photo is replaced on the same room, and the cleanup keeps the old file while another photo names it`() {
        record("p1", PhotoTarget(created.roomInstanceIds[0], privacyFlag = true))
        record("b1", PhotoTarget(created.roomInstanceIds[1]), PhotoIngestPlan.ReuseExistingAsset(path("p1"), "hash-p1"))
        assertEquals(PhotoReplaceResult.Replaced("p2"), replace("p1", "p2"))
        assertEquals(NOW + 5, row("p1")?.deleted_at)
        val new = row("p2")!!
        assertEquals(listOf(created.roomInstanceIds[0], null, null, 1L), listOf(new.room_instance_id, new.inspection_item_id, new.item_stable_id, new.privacy_flag))
        val cleanup = OrphanedAssetCleanup(db) { true }
        val kept = cleanup.run().deleted
        db.photoQueries.softDelete(deleted_at = NOW + 6, id = "b1")
        assertEquals(listOf(emptyList(), listOf(path("p1"))), listOf(kept, cleanup.run().deleted))
    }

    @Test fun `an item photo is replaced on its stable id before and after the rating, and the rating and other photos stay`() {
        val bedroom = created.roomInstanceIds[1]
        record("r1", PhotoTarget(bedroom))
        record("p1", PhotoTarget(bedroom, privacyFlag = true, itemStableId = "BED-WALL-01"))
        replace("p1", "p2")
        repo.setItemStatus(created.inspectionId, bedroom, "BED-WALL-01", "POOR", "cracked")
        val item = db.inspectionItemQueries.selectActiveByRoomAndStableId(created.inspectionId, bedroom, "BED-WALL-01").executeAsOne()
        assertEquals(PhotoReplaceResult.Replaced("p3"), replace("p2", "p3"))
        assertEquals(PhotoReplaceResult.Replaced("p4"), replace("p3", "p4"))
        record("q1", PhotoTarget(bedroom, inspectionItemId = item.id))
        assertEquals(PhotoReplaceResult.Replaced("q2"), replace("q1", "q2"))
        assertEquals(listOf(item.id, "BED-WALL-01", 1L, item.id), listOf(row("p4")?.inspection_item_id, row("p4")?.item_stable_id, row("p4")?.privacy_flag, row("q2")?.inspection_item_id))
        assertEquals(item, db.inspectionItemQueries.selectActiveByRoomAndStableId(created.inspectionId, bedroom, "BED-WALL-01").executeAsOne())
        assertEquals(setOf("r1", "p4", "q2"), db.photoQueries.selectByRoomInstance(bedroom).executeAsList().map { it.id }.toSet())
    }

    @Test fun `a removed old photo, a failed removal and a refused new photo record nothing and keep the old photo`() {
        record("p1", PhotoTarget(created.roomInstanceIds[0]))
        db.photoQueries.softDelete(deleted_at = NOW, id = "p1")
        assertEquals(PhotoReplaceResult.OldPhotoNotActive, replace("p1", "p2"))
        record("p3", PhotoTarget(created.roomInstanceIds[0]))
        driver.execute(null, "CREATE TRIGGER block BEFORE UPDATE OF deleted_at ON photo BEGIN SELECT RAISE(ABORT, 'blocked'); END", 0)
        assertFails { replace("p3", "p4") }
        driver.execute(null, "DROP TRIGGER block", 0)
        CaptureTestFixtures.finalize(db, created.inspectionId, NOW)
        assertIs<PhotoReplaceResult.Refused>(replace("p3", "p5"))
        assertFails { replace("p3", "p6", PhotoIngestPlan.ReuseExistingAsset(path("p3"), "hash-p3")) }
        assertEquals(listOf(null, null, null, null, null), listOf(row("p2"), row("p3")?.deleted_at, row("p4"), row("p5"), row("p6")))
    }

    @Test fun `a retake with the hash of the old photo records nothing, removes the old photo and deletes no file`() {
        val (hall, bedroom) = created.roomInstanceIds[0] to created.roomInstanceIds[1]
        record("p1", PhotoTarget(hall, privacyFlag = true))
        record("b1", PhotoTarget(bedroom), PhotoIngestPlan.ReuseExistingAsset(path("p1"), "hash-p1"))
        record("q1", PhotoTarget(bedroom, itemStableId = "BED-WALL-01"))
        val discarded = mutableListOf<String>()
        val same = PhotoReplaceResult.SameContentOldRemoved
        assertEquals(same, replace("p1", "p2", PhotoIngestPlan.ReuseExistingAsset(path("p1"), "hash-p1")) { discarded.add(it) })
        assertEquals(same, replace("q1", "q2", PhotoIngestPlan.WriteNewAsset(path("q2"), "hash-q1")) { discarded.add(it) })
        assertEquals(listOf(NOW + 5, null, NOW + 5, null), listOf(row("p1")?.deleted_at, row("p2"), row("q1")?.deleted_at, row("q2")))
        assertEquals(listOf(emptyList<String>(), emptyList(), listOf("b1")), listOf(discarded, db.photoQueries.selectByRoomInstance(hall).executeAsList().map { it.id }, db.photoQueries.selectByRoomInstance(bedroom).executeAsList().map { it.id }))
        // The file of p1 stays while b1 names it; the file of q1 is a cleanup candidate.
        assertEquals(listOf(path("q1")), OrphanedAssetCleanup(db) { true }.pendingDeletions())
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
