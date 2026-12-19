package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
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
import kotlin.test.assertIs

/** A photo run photo on real SQLite: rate OK rates only an unrated item that allows the OK status, then records the photo. */
class PhotoRunSaveTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var recorder: PhotoAssociationRecorder
    private lateinit var runSave: PhotoRunSave
    private lateinit var property: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { NOW })
        recorder = PhotoAssociationRecorder(db, ClockMs { NOW })
        runSave = PhotoRunSave(db, repo)
        property = DbTestFixtures.insertProperty(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    /** A ROUTINE inspection on the routine template, plus BED-DOOR-01 that allows only MONITOR and NOT_APPLICABLE. */
    private fun routine(): Pair<String, List<String>> {
        val version = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "BED-DOOR-01", "BEDROOM", sort = 3, allowedStatuses = listOf("MONITOR", "NOT_APPLICABLE"))
        val created = repo.createInspection("ROUTINE", property, null, version, NOW)
        return created.inspectionId to created.roomInstanceIds
    }

    private fun annual(): Pair<String, String> {
        val version = DbTestFixtures.insertTemplateVersion(db, uuid, type = "ANNUAL")
        CaptureTestFixtures.insertTemplateRoomDef(db, uuid, version, roomKey = "BEDROOM", repeatable = false, sort = 0)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "BED-WALL-01", "BEDROOM", sort = 0, allowedStatuses = CaptureTestFixtures.ANNUAL_STATUSES)
        val created = repo.createInspection("ANNUAL", property, null, version, NOW)
        return created.inspectionId to created.roomInstanceIds.single()
    }

    private fun save(inspectionId: String, room: String, stableId: String, rateOk: Boolean) =
        runSave.save(inspectionId, room, stableId, rateOk) { target ->
            val photoId = uuid.next()
            recorder.record(
                PhotoIngestPlan.WriteNewAsset(MediaPaths.photoRelPath(property, inspectionId, photoId), "hash-$photoId"),
                photoId, target, PhotoSource.CAMERA, null, NewAssetDiscard { true },
            )
        }

    private fun item(inspectionId: String, room: String, stableId: String) =
        db.inspectionItemQueries.selectActiveByRoomAndStableId(inspectionId, room, stableId).executeAsOneOrNull()

    @Test fun `rate OK rates an unrated item GOOD, or NO_ISSUE for ANNUAL, and links the photo`() {
        assertEquals(listOf("GOOD", "GOOD", "GOOD", "NO_ISSUE"), listOf("ROUTINE", "INGOING", "EXIT", "ANNUAL").map(::okStatus))
        val (routineId, rooms) = routine()
        val recorded = assertIs<PhotoAssociationResult.Recorded>(save(routineId, rooms[1], "BED-WALL-01", rateOk = true))
        val item = item(routineId, rooms[1], "BED-WALL-01")!!
        assertEquals("GOOD", item.status)
        assertEquals(item.id, db.photoQueries.selectById(recorded.photoId).executeAsOne().inspection_item_id)
        val (annualId, bedroom) = annual()
        assertIs<PhotoAssociationResult.Recorded>(save(annualId, bedroom, "BED-WALL-01", rateOk = true))
        assertEquals("NO_ISSUE", item(annualId, bedroom, "BED-WALL-01")?.status)
    }

    @Test fun `rate OK off, an existing rating and an item without the OK status keep their rating`() {
        val (id, rooms) = routine()
        assertIs<PhotoAssociationResult.Recorded>(save(id, rooms[1], "BED-WALL-01", rateOk = false))
        assertEquals(null, item(id, rooms[1], "BED-WALL-01"))
        repo.setItemStatus(id, rooms[0], "KIT-BENCH-01", "POOR", null)
        assertIs<PhotoAssociationResult.Recorded>(save(id, rooms[0], "KIT-BENCH-01", rateOk = true))
        assertEquals("POOR", item(id, rooms[0], "KIT-BENCH-01")?.status)
        assertIs<PhotoAssociationResult.Recorded>(save(id, rooms[1], "BED-DOOR-01", rateOk = true))
        assertEquals(null, item(id, rooms[1], "BED-DOOR-01"))
    }

    @Test fun `a refused photo rolls the rating back`() {
        val (id, rooms) = routine()
        // KIT-ROOM-01 is a room panorama: setItemStatus rates it, and the recorder refuses an item photo for it.
        assertIs<PhotoAssociationResult.RejectedByGuard>(save(id, rooms[0], "KIT-ROOM-01", rateOk = true))
        assertEquals(null, item(id, rooms[0], "KIT-ROOM-01"))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
