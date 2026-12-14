package nz.myinspection.core.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** insertItemPhoto and linkPendingItemPhotos on real SQLite: an item photo needs no rating, and the first rating links it. */
class ItemPhotoQueriesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var inspection: String
    private lateinit var property: String
    private lateinit var kitchen: String
    private lateinit var bedroom: String
    private lateinit var bedroom2: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, template, "KIT-SINK-01", "KITCHEN", sort = 3)
        val repo = InspectionRepository(db, uuid, ClockMs { NOW })
        repo.setRepeatableRoomCount(property, "BEDROOM", 2)
        val created = repo.createInspection("ROUTINE", property, null, template, NOW)
        inspection = created.inspectionId
        kitchen = created.roomInstanceIds[0]
        bedroom = created.roomInstanceIds[1]
        bedroom2 = created.roomInstanceIds[2]
    }

    @AfterTest fun tearDown() = driver.close()

    private fun insert(id: String, room: String, stableId: String) = db.photoQueries.insertItemPhoto(
        id = id, room_instance_id = room, item_stable_id = stableId, rel_path = "p/$id.jpg", content_hash = "h-$id",
        exif_time_ms = null, source = "CAMERA", privacy_flag = 0, created_at = NOW, updated_at = NOW,
    ).value

    private fun itemIdOf(photo: String) = db.photoQueries.selectById(photo).executeAsOne().inspection_item_id

    private fun newItemRow(room: String, stableId: String): String = uuid.next().also {
        db.inspectionItemQueries.insert(it, inspection, room, stableId, "GOOD", null, null, NOW, NOW)
    }

    @Test fun `an item photo before its rating is stored with its stable id and no item row`() {
        assertEquals(1L, insert("a", bedroom, "BED-WALL-01"))
        assertEquals(listOf("BED-WALL-01", null), db.photoQueries.selectById("a").executeAsOne().let { listOf(it.item_stable_id, it.inspection_item_id) })
    }

    @Test fun `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection`() {
        assertEquals(0L, insert("a", kitchen, "BED-WALL-01"))
        assertEquals(0L, insert("p", kitchen, "KIT-ROOM-01"))
        assertEquals(0L, insert("b", bedroom, "NO-SUCH-01"))
        driver.execute(null, "INSERT INTO property_item_override (id, property_id, stable_id, suppressed, created_at, updated_at) VALUES ('o', '$property', 'KIT-BENCH-01', 1, $NOW, $NOW)", 0)
        assertEquals(0L, insert("c", kitchen, "KIT-BENCH-01"))
        driver.execute(null, "UPDATE room_instance SET deleted_at = $NOW WHERE id = '$kitchen'", 0)
        assertEquals(0L, insert("e", kitchen, "KIT-SINK-01"))
        driver.execute(null, "UPDATE inspection SET deleted_at = $NOW WHERE id = '$inspection'", 0)
        assertEquals(0L, insert("f", bedroom, "BED-WALL-01"))
        driver.execute(null, "UPDATE inspection SET deleted_at = NULL WHERE id = '$inspection'", 0)
        CaptureTestFixtures.finalize(db, inspection, NOW)
        assertEquals(0L, insert("d", bedroom, "BED-WALL-01"))
        assertEquals(0L, db.photoQueries.selectByRoomInstance(bedroom).executeAsList().size.toLong())
    }

    @Test fun `an item photo of a rated item takes the item row at once`() {
        val item = newItemRow(bedroom, "BED-WALL-01")
        assertEquals(1L, insert("a", bedroom, "BED-WALL-01"))
        assertEquals(item, itemIdOf("a"))
    }

    @Test fun `the insert needs an active item of the inspection's template version and ignores other overrides and item rows`() {
        CaptureTestFixtures.insertCheckItemDef(db, uuid, DbTestFixtures.insertTemplateVersion(db, uuid, version = 2), "KIT-OTHER-01", "KITCHEN", sort = 9)
        driver.execute(null, "UPDATE check_item_def SET deleted_at = $NOW WHERE stable_id = 'KIT-SINK-01'", 0)
        val other = DbTestFixtures.insertProperty(db, uuid)
        driver.execute(null, "INSERT INTO property_item_override (id, property_id, stable_id, suppressed, created_at, updated_at, deleted_at) VALUES " +
            "('o1', '$other', 'BED-WALL-01', 1, $NOW, $NOW, NULL), ('o2', '$property', 'BED-WALL-01', 0, $NOW, $NOW, NULL), " +
            "('o3', '$property', 'BED-WALL-01', 1, $NOW, $NOW, $NOW), ('o4', '$property', 'KIT-BENCH-01', 1, $NOW, $NOW, NULL)", 0)
        listOf(bedroom2 to "BED-WALL-01", bedroom to "BED-OTHER-01", bedroom to "BED-WALL-01").forEach { (room, stableId) -> newItemRow(room, stableId) }
        driver.execute(null, "UPDATE inspection_item SET deleted_at = $NOW WHERE room_instance_id = '$bedroom' AND stable_id = 'BED-WALL-01'", 0)
        assertEquals(listOf(0L, 0L, 1L), listOf(Triple("a", kitchen, "KIT-OTHER-01"), Triple("b", kitchen, "KIT-SINK-01"), Triple("c", bedroom, "BED-WALL-01")).map { (id, room, stableId) -> insert(id, room, stableId) })
        assertEquals(null, itemIdOf("c"))
    }

    @Test fun `linking sets the new item row on the pending photos of that room instance and stable id only`() {
        insert("a", kitchen, "KIT-BENCH-01")
        insert("b", kitchen, "KIT-SINK-01")
        insert("c", bedroom, "BED-WALL-01")
        insert("d", bedroom2, "BED-WALL-01")
        val links = listOf(newItemRow(kitchen, "KIT-BENCH-01"), newItemRow(bedroom, "BED-WALL-01"))
        assertEquals(listOf(1L, 1L), links.map { db.photoQueries.linkPendingItemPhotos(inspection_item_id = it, updated_at = NOW + 1).value })
        assertEquals(listOf(links[0], null, links[1], null), listOf("a", "b", "c", "d").map { itemIdOf(it) })
    }

    @Test fun `linking changes nothing after finalize`() {
        insert("a", bedroom, "BED-WALL-01")
        val item = newItemRow(bedroom, "BED-WALL-01")
        CaptureTestFixtures.finalize(db, inspection, NOW)
        assertEquals(0L, db.photoQueries.linkPendingItemPhotos(inspection_item_id = item, updated_at = NOW + 1).value)
        assertEquals(null, itemIdOf("a"))
    }

    @Test fun `linking skips a linked photo, a deleted photo and a deleted item row`() {
        val old = newItemRow(bedroom, "BED-WALL-01")
        listOf(Triple("a", bedroom, "BED-WALL-01"), Triple("b", bedroom2, "BED-WALL-01"), Triple("c", kitchen, "KIT-SINK-01")).forEach { (id, room, stableId) -> insert(id, room, stableId) }
        val gone = newItemRow(kitchen, "KIT-SINK-01")
        driver.execute(null, "UPDATE inspection_item SET deleted_at = $NOW WHERE id IN ('$old', '$gone')", 0)
        driver.execute(null, "UPDATE photo SET deleted_at = $NOW WHERE id = 'b'", 0)
        val links = listOf(newItemRow(bedroom, "BED-WALL-01"), newItemRow(bedroom2, "BED-WALL-01"), gone)
        assertEquals(listOf(0L, 0L, 0L), links.map { db.photoQueries.linkPendingItemPhotos(inspection_item_id = it, updated_at = NOW + 1).value })
        assertEquals(listOf(old, null, null), listOf("a", "b", "c").map { itemIdOf(it) })
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
