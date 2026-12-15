package nz.myinspection.core.capture

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.DbCompletenessChecker
import nz.myinspection.core.finalize.InspectionSnapshotAssembler
import nz.myinspection.core.finalize.MissingItem
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.PhotoAssociationRecorder
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoSource
import nz.myinspection.core.media.PhotoTarget
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** An item photo saved before the item has a rating: stored by stable id, linked at the first rating, never a room photo. */
class ItemPhotoBeforeRatingTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var recorder: PhotoAssociationRecorder
    private lateinit var created: CreatedInspection
    private lateinit var property: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { NOW })
        recorder = PhotoAssociationRecorder(db, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        created = repo.createInspection("ROUTINE", property, null, CaptureTestFixtures.insertRoutineTemplate(db, uuid), NOW)
    }

    @AfterTest fun tearDown() = driver.close()

    private val kitchen get() = created.roomInstanceIds[0]
    private val bedroom get() = created.roomInstanceIds[1]

    private fun record(photoId: String, target: PhotoTarget) = recorder.record(
        PhotoIngestPlan.WriteNewAsset(MediaPaths.photoRelPath(property, created.inspectionId, photoId), "hash-$photoId"),
        photoId, target, PhotoSource.CAMERA, null, NewAssetDiscard { true },
    )

    private fun row(photoId: String) = db.photoQueries.selectById(photoId).executeAsOne()

    @Test fun `a photo of an unrated item is recorded with its stable id and no item row`() {
        assertIs<PhotoAssociationResult.Recorded>(record("p1", PhotoTarget(bedroom, itemStableId = "BED-WALL-01")))
        assertEquals("BED-WALL-01", row("p1").item_stable_id)
        assertEquals(null, row("p1").inspection_item_id)
    }

    @Test fun `a target with both an item row and a stable id is refused`() {
        assertFailsWith<IllegalArgumentException> { PhotoTarget(bedroom, inspectionItemId = "x", itemStableId = "BED-WALL-01") }
    }

    @Test fun `the first rating links the pending photo to the new item row`() {
        record("p1", PhotoTarget(bedroom, itemStableId = "BED-WALL-01"))
        repo.setItemStatus(created.inspectionId, bedroom, "BED-WALL-01", "GOOD", null)
        val item = db.inspectionItemQueries.selectByInspection(created.inspectionId).executeAsList().single()
        assertEquals(item.id, row("p1").inspection_item_id)
    }

    @Test fun `a pending item photo is not a room photo for capture, finalize and the snapshot`() {
        record("p1", PhotoTarget(kitchen, itemStableId = "KIT-BENCH-01"))
        assertTrue(repo.missingPhotos(created.inspectionId).missingRoomPanoramas.any { it.roomInstanceId == kitchen })
        assertTrue(MissingItem(kitchen, "KIT-ROOM-01") in DbCompletenessChecker(db).check(created.inspectionId).itemsMissingMandatoryPhoto)
        assertEquals(listOf(false), InspectionSnapshotAssembler.assemble(db, created.inspectionId, null).photos.map { it.isRoomLevel })
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
