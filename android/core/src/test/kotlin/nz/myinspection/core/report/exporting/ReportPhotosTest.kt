package nz.myinspection.core.report.exporting

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.*
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.model.PhotoSnapshot
import nz.myinspection.core.report.ReportPhoto

/** ReportPhotos on real SQLite: one bedroom with a rated wall and a door without a rating. */
class ReportPhotosTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var bedroom: String
    private lateinit var wall: String

    @BeforeTest fun setUp() {
        val uuid = Uuid7Generator()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, template, "BED-DOOR-01", "BEDROOM", sort = 3)
        val inspection = DbTestFixtures.insertDraftInspection(db, uuid, DbTestFixtures.insertProperty(db, uuid), template)
        bedroom = DbTestFixtures.insertRoomInstance(db, uuid, inspection)
        wall = DbTestFixtures.insertInspectionItem(db, uuid, inspection, bedroom, "BED-WALL-01", "POOR")
    }

    @AfterTest fun tearDown() = driver.close()

    @Test
    fun `room photos and item photos keep their own place and count, in the order of their ids`() {
        // The hashes follow the insert order, so neither the insert order nor the hash index gives the id order.
        for ((i, photo) in listOf("d" to null, "c" to wall, "b" to null, "a" to wall).withIndex())
            db.photoQueries.insert(photo.first, photo.second, bedroom, "photos/${photo.first}.jpg", "h-$i", null, "CAMERA", 0, 1, 1)
        val photos = ReportPhotos(db).of(bedroom, 3, listOf("without-photo", wall))
        assertEquals(listOf("b" to "3.R.01", "d" to "3.R.02"), photos.room.map { it.id to it.reference })
        assertEquals(listOf("a" to "3.2.01", "c" to "3.2.02"), photos.byItem[wall]?.map { it.id to it.reference })
        assertEquals(emptyList(), photos.byItem["without-photo"])
    }

    @Test
    fun `a photo keeps the values of its row, and only a photo of the room itself is a room-level photo`() {
        db.photoQueries.insert("p", wall, bedroom, "photos/p.jpg", "h-p", 5, "CAMERA", 1, 7, 8)
        db.photoQueries.insert("q", null, bedroom, "photos/q.jpg", "h-q", null, "IMPORTED", 0, 9, 10)
        db.photoQueries.insertItemPhoto(
            id = "r", room_instance_id = bedroom, item_stable_id = "BED-DOOR-01", rel_path = "photos/r.jpg", content_hash = "h-r",
            exif_time_ms = null, source = "CAMERA", privacy_flag = 0, created_at = 11, updated_at = 12,
        )
        val photos = ReportPhotos(db).of(bedroom, 1, listOf(wall))
        assertEquals(listOf(ReportPhoto("p", PhotoSnapshot("h-p", "CAMERA", 5, false), true, "1.1.01", 7)), photos.byItem[wall])
        val roomPhoto = ReportPhoto("q", PhotoSnapshot("h-q", "IMPORTED", null, true), false, "1.R.01", 9)
        val unratedItemPhoto = ReportPhoto("r", PhotoSnapshot("h-r", "CAMERA", null, false), false, "1.R.02", 11)
        assertEquals(listOf(roomPhoto, unratedItemPhoto), photos.room)
    }
}
