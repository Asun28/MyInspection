package nz.myinspection.core.capture

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Walk progress counts an item complete only when the stored photo policy finds no item photo gap for it (issue #608). */
class WalkProgressPhotoTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var property: String
    private lateinit var template: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun draft(policy: ItemPhotoPolicy) = repo.createInspection("ROUTINE", property, null, template, CaptureTestFixtures.NOW, photoPolicy = policy)

    private fun rate(c: CreatedInspection, room: String, id: String, status: String, note: String? = null) = repo.setItemStatus(c.inspectionId, room, id, status, note)

    /** Links one photo to the item row of [stableId] in [room]. */
    private fun photo(c: CreatedInspection, room: String, stableId: String) {
        val item = db.inspectionItemQueries.selectByInspection(c.inspectionId).executeAsList()
            .single { it.room_instance_id == room && it.stable_id == stableId }
        CaptureTestFixtures.insertRoomPhoto(db, uuid, room, inspectionItemId = item.id)
    }

    /** Completed and total items of each room, in walk order. */
    private fun counts(c: CreatedInspection) = repo.walkProgress(c.inspectionId).rooms.map { it.completedItems to it.totalItems }

    @Test fun `an EVERY_RATED_ITEM bedroom without its wall photo reads 0 of 1 and the walk completes only after the photo`() {
        val c = draft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        val (kitchen, bedroom) = c.roomInstanceIds
        listOf("KIT-ROOM-01", "KIT-BENCH-01").forEach { rate(c, kitchen, it, "GOOD") }
        rate(c, bedroom, "BED-WALL-01", "GOOD")
        CaptureTestFixtures.insertRoomPhoto(db, uuid, kitchen)
        photo(c, kitchen, "KIT-BENCH-01")
        assertEquals(listOf(2 to 2, 0 to 1), counts(c))
        assertFalse(repo.walkProgress(c.inspectionId).isComplete)
        photo(c, bedroom, "BED-WALL-01")
        assertEquals(listOf(2 to 2, 1 to 1), counts(c))
        assertTrue(repo.walkProgress(c.inspectionId).isComplete)
    }

    @Test fun `under ADVERSE_ONLY an item missing its note and its photo is deducted once and completes after both`() {
        val c = draft(ItemPhotoPolicy.ADVERSE_ONLY)
        val kitchen = c.roomInstanceIds[0]
        rate(c, kitchen, "KIT-ROOM-01", "GOOD")
        rate(c, kitchen, "KIT-BENCH-01", "FAIR")
        assertEquals(1 to 2, counts(c)[0])
        rate(c, kitchen, "KIT-BENCH-01", "FAIR", "chipped")
        assertEquals(1 to 2, counts(c)[0])
        photo(c, kitchen, "KIT-BENCH-01")
        assertEquals(2 to 2, counts(c)[0])
    }

    @Test fun `each bedroom instance reads its own wall photo and a NOT_APPLICABLE wall needs none`() {
        repo.setRepeatableRoomCount(property, "BEDROOM", 2)
        val c = draft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        val (_, bedroom1, bedroom2) = c.roomInstanceIds
        rate(c, bedroom1, "BED-WALL-01", "GOOD")
        rate(c, bedroom2, "BED-WALL-01", "GOOD")
        photo(c, bedroom2, "BED-WALL-01")
        assertEquals(listOf(0 to 1, 1 to 1), counts(c).drop(1))
        rate(c, bedroom1, "BED-WALL-01", "NOT_APPLICABLE")
        assertEquals(listOf(1 to 1, 1 to 1), counts(c).drop(1))
    }

    @Test fun `an inspection without a policy row reads ADVERSE_ONLY progress`() {
        val c = draft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        rate(c, c.roomInstanceIds[1], "BED-WALL-01", "GOOD")
        assertEquals(0 to 1, counts(c)[1])
        driver.execute(null, "DELETE FROM inspection_photo_policy", 0)
        assertEquals(1 to 1, counts(c)[1])
    }
}
