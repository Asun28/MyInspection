package nz.myinspection.core.application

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

/** The counts of the discard dialog, and the photo cleanup of a discarded draft after its Undo window, on real SQLite. */
class DraftCleanupTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var service: DraftDiscard
    private lateinit var property: String
    private lateinit var template: String
    private val uuid = Uuid7Generator()
    private var elapsed = 0L
    private val clock = ClockMs { NOW }
    private val repo get() = InspectionRepository(db, uuid, clock)

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        service = DraftDiscard(db, clock, ClockMs { elapsed })
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun draft(of: String = property) = repo.createInspection("ROUTINE", of, null, template, NOW)
    private fun room(d: CreatedInspection, key: String) = d.roomInstanceIds.first { db.roomInstanceQueries.selectById(it).executeAsOne().room_key == key }
    private fun photo(d: CreatedInspection) = CaptureTestFixtures.insertRoomPhoto(db, uuid, room(d, "KITCHEN"))
    private fun active(photo: String) = db.photoQueries.selectById(photo).executeAsOne().deleted_at == null

    @Test fun `counts are item rows, active photos and items with a note that is not blank`() {
        val d = draft()
        repo.setItemStatus(d.inspectionId, room(d, "KITCHEN"), "KIT-BENCH-01", "POOR", "cracked")
        repo.setItemStatus(d.inspectionId, room(d, "BEDROOM"), "BED-WALL-01", "GOOD", "  ")
        photo(d)
        db.photoQueries.softDelete(deleted_at = NOW, id = photo(d))
        assertEquals(DraftCounts(ratings = 2, photos = 1, notes = 1), draftCounts(db, d.inspectionId))
    }

    @Test fun `photos of a discarded draft stay until its window ends, and an active draft keeps its photos`() {
        val gone = draft()
        val gonephoto = photo(gone)
        val keptphoto = photo(draft(DbTestFixtures.insertProperty(db, uuid)))
        service.discard(gone.inspectionId)!!
        elapsed += 4_999
        assertEquals(0, service.removeEndedDiscardPhotos())
        assertEquals(true, active(gonephoto))
        elapsed += 1
        assertEquals(1, service.removeEndedDiscardPhotos())
        assertEquals(listOf(false, true), listOf(active(gonephoto), active(keptphoto)))
    }

    @Test fun `a new draft of the property ends the window, so the cleanup removes the photo at once`() {
        val d = draft()
        val p = photo(d)
        service.discard(d.inspectionId)!!
        service.create(property) { draft().inspectionId }
        assertEquals(1, service.removeEndedDiscardPhotos())
        assertEquals(false, active(p))
    }

    @Test fun `another property, a failed create and an Undo keep the photos, and a new process removes them at once`() {
        val d = draft()
        val p = photo(d)
        val token = service.discard(d.inspectionId)!!
        val other = DbTestFixtures.insertProperty(db, uuid)
        service.create(other) { draft(other).inspectionId }
        assertFails { service.create(property) { error("disk full") } }
        assertEquals(0, service.removeEndedDiscardPhotos())
        assertEquals(RestoreResult.RESTORED, service.restore(token))
        elapsed += 5_000
        assertEquals(0, service.removeEndedDiscardPhotos())
        assertEquals(true, active(p))
        service.discard(d.inspectionId)!!
        assertEquals(0, service.removeEndedDiscardPhotos())
        assertEquals(1, DraftDiscard(db, clock, ClockMs { elapsed }).removeEndedDiscardPhotos())
        assertEquals(false, active(p))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
