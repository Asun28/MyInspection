package nz.myinspection.core.capture

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.DbCompletenessChecker
import nz.myinspection.core.finalize.MissingItem
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The photo policy stored at creation decides the item photo gaps of capture and of finalize. */
class PhotoPolicyStoreTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository

    /** TestNG runs every method on one instance, so each test opens its own database. */
    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
    }

    @AfterTest fun tearDown() = driver.close()

    /** Creates a ROUTINE draft and rates the bedroom wall GOOD, with no photo. Returns the inspection and bedroom ids. */
    private fun ratedDraft(policy: ItemPhotoPolicy?): Pair<String, String> {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        val created = if (policy == null) repo.createInspection("ROUTINE", property, null, template, CaptureTestFixtures.NOW)
        else repo.createInspection("ROUTINE", property, null, template, CaptureTestFixtures.NOW, photoPolicy = policy)
        val bedroom = created.roomInstanceIds[1]
        repo.setItemStatus(created.inspectionId, bedroom, "BED-WALL-01", "GOOD", null)
        return created.inspectionId to bedroom
    }

    private fun storedRow(inspectionId: String) = db.inspectionPhotoPolicyQueries.selectByInspection(inspectionId).executeAsOne()

    private fun itemGaps(inspectionId: String) = repo.missingPhotos(inspectionId).missingItemPhotos

    private fun finalizeGaps(inspectionId: String) =
        DbCompletenessChecker(db).check(inspectionId).itemsMissingMandatoryPhoto.filter { it.stableId == "BED-WALL-01" }

    @Test fun `EVERY_RATED_ITEM is stored at creation and capture and finalize report the GOOD item without a photo`() {
        val (inspection, bedroom) = ratedDraft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        assertEquals("EVERY_RATED_ITEM", storedRow(inspection))
        assertEquals(listOf(MissingItemPhoto(bedroom, "BED-WALL-01")), itemGaps(inspection))
        assertEquals(listOf(MissingItem(bedroom, "BED-WALL-01")), finalizeGaps(inspection))
    }

    @Test fun `no policy argument stores ADVERSE_ONLY and the GOOD item needs no photo`() {
        val (inspection, _) = ratedDraft(null)
        assertEquals("ADVERSE_ONLY", storedRow(inspection))
        assertEquals(emptyList(), itemGaps(inspection))
        assertEquals(emptyList(), finalizeGaps(inspection))
    }

    @Test fun `an inspection without a policy row reads ADVERSE_ONLY`() {
        val (inspection, _) = ratedDraft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        driver.execute(null, "DELETE FROM inspection_photo_policy", 0)
        assertEquals(emptyList(), itemGaps(inspection))
        assertEquals(emptyList(), finalizeGaps(inspection))
    }
}
