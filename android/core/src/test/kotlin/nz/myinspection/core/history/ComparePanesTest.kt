package nz.myinspection.core.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The earlier pane of compare mode: paired by room key and instance, items also by stable id, one photo, one outcome. */
class ComparePanesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var earlier: String
    private lateinit var earlierKitchen: String
    private lateinit var earlierBed1: String
    private lateinit var kitchen: String
    private lateinit var bed1: String
    private lateinit var bed2: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        val repo = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
        val property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, template, "KIT-TAP-01", "KITCHEN", sort = 3)
        val old = repo.createInspection("ROUTINE", property, null, template, 1_000)
        earlier = old.inspectionId
        earlierKitchen = old.roomInstanceIds[0]
        earlierBed1 = old.roomInstanceIds[1]
        val earlierBed2 = DbTestFixtures.insertRoomInstance(db, uuid, earlier, "BEDROOM", instanceNo = 2)
        photo("tap-0", earlierKitchen, at = 10, stableId = "KIT-TAP-01")
        photo("room-2", earlierKitchen, at = 200)
        photo("room-1", earlierKitchen, at = 100, hash = "hash-z")
        photo("room-1b", earlierKitchen, at = 100, hash = "hash-a")
        repo.setItemStatus(earlier, earlierKitchen, "KIT-BENCH-01", "GOOD", null)
        repo.setItemStatus(earlier, earlierBed1, "BED-WALL-01", "GOOD", null)
        photo("wall-1", earlierBed1, at = 100, stableId = "BED-WALL-01")
        repo.setItemStatus(earlier, earlierBed2, "BED-WALL-01", "POOR", null)
        val bed2Item = db.inspectionItemQueries.selectActiveByRoomAndStableId(earlier, earlierBed2, "BED-WALL-01").executeAsOne()
        photo("wall-2", earlierBed2, at = 100, itemId = bed2Item.id)
        val current = repo.createInspection("ROUTINE", property, null, template, 2_000)
        kitchen = current.roomInstanceIds[0]
        bed1 = current.roomInstanceIds[1]
        bed2 = DbTestFixtures.insertRoomInstance(db, uuid, current.inspectionId, "BEDROOM", instanceNo = 2)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun photo(id: String, room: String, at: Long, stableId: String? = null, itemId: String? = null, hash: String = "hash-$id") {
        if (stableId != null) {
            db.photoQueries.insertItemPhoto(
                id = id, room_instance_id = room, item_stable_id = stableId, rel_path = "photos/$id.jpg", content_hash = hash,
                exif_time_ms = at, source = "CAMERA", privacy_flag = 0, created_at = at, updated_at = at,
            )
        } else {
            db.photoQueries.insert(
                id = id, inspection_item_id = itemId, room_instance_id = room, rel_path = "photos/$id.jpg", content_hash = hash,
                exif_time_ms = at, source = "CAMERA", privacy_flag = 0, created_at = at, updated_at = at,
            )
        }
        checkNotNull(db.photoQueries.selectById(id).executeAsOneOrNull()) { "photo $id not inserted" }
    }

    private fun localState(photoId: String, state: String) = db.mediaArchiveQueries.insertLocalAssetState(
        rel_path = "photos/$photoId.jpg", content_hash = "hash-$photoId", byte_size = 1, state = state, changed_at = 1, reason = "test",
    )

    private fun panes(readable: PhotoReadable = PhotoReadable { true }) = ComparePanes(db, readable)

    private fun ready(photoId: String) = EarlierPane(PaneOutcome.READY, photoId, "photos/$photoId.jpg")

    @Test fun `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo`() {
        assertEquals(ready("room-1"), panes().pane(kitchen, null, earlier))
        assertEquals(ready("room-1"), panes().pane(kitchen, "KIT-ROOM-01", earlier))
        assertEquals(EarlierPane(PaneOutcome.NO_PHOTO, null, null), panes().pane(bed2, null, earlier))
    }

    @Test fun `an item pairs by room instance and stable id, a pending photo counts, no photo reads NO_PHOTO, and no item reads NO_MATCH`() {
        assertEquals(ready("wall-1"), panes().pane(bed1, "BED-WALL-01", earlier))
        assertEquals(ready("wall-2"), panes().pane(bed2, "BED-WALL-01", earlier))
        assertEquals(ready("tap-0"), panes().pane(kitchen, "KIT-TAP-01", earlier))
        assertEquals(EarlierPane(PaneOutcome.NO_PHOTO, null, null), panes().pane(kitchen, "KIT-BENCH-01", earlier))
        driver.execute(null, "UPDATE inspection_item SET deleted_at = 1 WHERE stable_id = 'KIT-BENCH-01'", 0)
        assertEquals(EarlierPane(PaneOutcome.NO_MATCH, null, null), panes().pane(kitchen, "KIT-BENCH-01", earlier))
    }

    @Test fun `a removed earlier room reads NO_MATCH`() {
        driver.execute(null, "UPDATE room_instance SET deleted_at = 1 WHERE id = '$earlierBed1'", 0)
        assertEquals(EarlierPane(PaneOutcome.NO_MATCH, null, null), panes().pane(bed1, "BED-WALL-01", earlier))
        assertEquals(ready("wall-2"), panes().pane(bed2, "BED-WALL-01", earlier))
    }

    @Test fun `an archived or restoring photo reads ARCHIVED, and an unreadable or failing read reads FAILED`() {
        localState("room-1", "ARCHIVED")
        localState("wall-1", "RESTORING")
        localState("wall-2", "PRESENT")
        assertEquals(EarlierPane(PaneOutcome.ARCHIVED, "room-1", "photos/room-1.jpg"), panes().pane(kitchen, null, earlier))
        assertEquals(EarlierPane(PaneOutcome.ARCHIVED, "wall-1", "photos/wall-1.jpg"), panes().pane(bed1, "BED-WALL-01", earlier))
        assertEquals(ready("wall-2"), panes().pane(bed2, "BED-WALL-01", earlier))
        val unreadable = panes { it != "photos/wall-2.jpg" }
        assertEquals(EarlierPane(PaneOutcome.FAILED, "wall-2", "photos/wall-2.jpg"), unreadable.pane(bed2, "BED-WALL-01", earlier))
        val throwing = panes { error("media store unavailable") }
        assertEquals(EarlierPane(PaneOutcome.FAILED, "wall-2", "photos/wall-2.jpg"), throwing.pane(bed2, "BED-WALL-01", earlier))
    }

    private fun mark(photoId: String) = driver.execute(null, "UPDATE photo SET privacy_flag = 1 WHERE id = '$photoId'", 0)

    @Test fun `a pane has the tenant mark of the photo that it names, and not the mark of another photo of its target`() {
        listOf("room-1b", "room-2", "wall-1").forEach(::mark)
        assertEquals(ready("room-1"), panes().pane(kitchen, null, earlier))
        assertEquals(ready("wall-1").copy(hasTenantBelongings = true), panes().pane(bed1, "BED-WALL-01", earlier))
        assertEquals(ready("wall-2"), panes().pane(bed2, "BED-WALL-01", earlier))
        mark("room-1")
        assertEquals(ready("room-1").copy(hasTenantBelongings = true), panes().pane(kitchen, null, earlier))
    }

    @Test fun `a marked photo that is archived or that cannot be read keeps its mark`() {
        listOf("room-1", "wall-2").forEach(::mark)
        localState("room-1", "ARCHIVED")
        assertEquals(EarlierPane(PaneOutcome.ARCHIVED, "room-1", "photos/room-1.jpg", hasTenantBelongings = true), panes().pane(kitchen, null, earlier))
        assertEquals(EarlierPane(PaneOutcome.FAILED, "wall-2", "photos/wall-2.jpg", hasTenantBelongings = true), panes { false }.pane(bed2, "BED-WALL-01", earlier))
    }
}
