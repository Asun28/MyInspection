package nz.myinspection.core.capture

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.NewAssetDiscard
import nz.myinspection.core.media.PhotoAssociationRecorder
import nz.myinspection.core.media.PhotoIngestPlan
import nz.myinspection.core.media.PhotoSource
import nz.myinspection.core.media.PhotoTarget
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The photo run items of one room: template order, no panorama, photographed, not applicable or suppressed item. */
class PhotoRunItemsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var property: String
    private lateinit var created: CreatedInspection

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    /** A kitchen whose item definitions are inserted out of sort order. */
    private fun start(policy: ItemPhotoPolicy) {
        val version = DbTestFixtures.insertTemplateVersion(db, uuid, type = "ROUTINE")
        CaptureTestFixtures.insertTemplateRoomDef(db, uuid, version, roomKey = "KITCHEN", repeatable = false, sort = 0)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "KIT-TAP-01", "KITCHEN", sort = 3)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "KIT-ROOM-01", "KITCHEN", sort = 0, photoRule = "ROOM_PANORAMA")
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "KIT-SINK-01", "KITCHEN", sort = 2)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, version, "KIT-BENCH-01", "KITCHEN", sort = 1, photoRule = "ADVERSE_ONLY")
        created = repo.createInspection("ROUTINE", property, null, version, NOW, photoPolicy = policy)
    }

    private val kitchen get() = created.roomInstanceIds.single()

    private fun run() = repo.photoRunItems(created.inspectionId, kitchen)

    @Test fun `the run lists the unrated items in template order and leaves out the panorama item`() {
        start(ItemPhotoPolicy.EVERY_RATED_ITEM)
        assertEquals(
            listOf(PhotoRunItem("KIT-BENCH-01", false), PhotoRunItem("KIT-SINK-01", false), PhotoRunItem("KIT-TAP-01", false)),
            run(),
        )
    }

    @Test fun `a pending item photo and a not applicable rating take items out of the run, a rated item stays`() {
        start(ItemPhotoPolicy.EVERY_RATED_ITEM)
        val photoId = uuid.next()
        PhotoAssociationRecorder(db, ClockMs { NOW }).record(
            PhotoIngestPlan.WriteNewAsset(MediaPaths.photoRelPath(property, created.inspectionId, photoId), "hash-$photoId"),
            photoId, PhotoTarget(kitchen, itemStableId = "KIT-BENCH-01"), PhotoSource.CAMERA, null, NewAssetDiscard { true },
        )
        repo.setItemStatus(created.inspectionId, kitchen, "KIT-SINK-01", "NOT_APPLICABLE", null)
        repo.setItemStatus(created.inspectionId, kitchen, "KIT-TAP-01", "GOOD", null)
        assertEquals(listOf(PhotoRunItem("KIT-TAP-01", true)), run())
    }

    @Test fun `a suppressed item is not a run item`() {
        start(ItemPhotoPolicy.EVERY_RATED_ITEM)
        repo.setItemSuppression(property, "KIT-SINK-01", suppressed = true)
        assertEquals(listOf("KIT-BENCH-01", "KIT-TAP-01"), run().map { it.stableId })
    }

    @Test fun `an ADVERSE_ONLY inspection has no run items`() {
        start(ItemPhotoPolicy.ADVERSE_ONLY)
        assertEquals(emptyList(), run())
    }

    @Test fun `a room that is not in the inspection has no run items`() {
        start(ItemPhotoPolicy.EVERY_RATED_ITEM)
        assertEquals(emptyList(), repo.photoRunItems(created.inspectionId, "no-such-room"))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
