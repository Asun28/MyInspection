package nz.myinspection.core.report.exporting

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.*
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.model.InspectionItemSnapshot

/** ReportRooms on real SQLite: a kitchen and three bedrooms, inserted against the template order. */
class ReportRoomsTest {
    private val uuid = Uuid7Generator()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var template: String
    private lateinit var inspection: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        sql("DROP INDEX idx_room_instance_active") // the room query has no ORDER BY, and this index hides that
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        CaptureTestFixtures.insertCheckItemDef(db, uuid, template, "OLD", "KITCHEN", 9)
        sql("UPDATE check_item_def SET text_zh = 'zh ' || stable_id")
        inspection = DbTestFixtures.insertDraftInspection(db, uuid, DbTestFixtures.insertProperty(db, uuid), template)
        photo("r", room("BEDROOM", 3))
        item(room("BEDROOM", 2), "BED-WALL-01")
        room("BEDROOM", 1)
        val kitchen = room("KITCHEN", 1)
        photo("p", kitchen, item(kitchen, "KIT-BENCH-01"))
        item(kitchen, "KIT-ROOM-01")
        sql("UPDATE inspection_item SET note = 'worn', wear_or_damage = 'DAMAGE' WHERE stable_id = 'KIT-BENCH-01'")
    }

    @AfterTest fun tearDown() = driver.close()

    private fun sql(text: String) { driver.execute(null, text, 0) }
    private fun room(key: String, number: Long) = DbTestFixtures.insertRoomInstance(db, uuid, inspection, key, number)
    private fun item(room: String, stableId: String) = DbTestFixtures.insertInspectionItem(db, uuid, inspection, room, stableId, "POOR")
    private fun photo(id: String, room: String, item: String? = null) {
        db.photoQueries.insert(id, item, room, "photos/$id.jpg", "h-$id", null, "CAMERA", 0, 1, 1)
    }
    private fun rooms() = ReportRooms(db).of(inspection, template)

    @Test
    fun `rooms, items and photos come in template order with their names, and a room without an item and a photo is left out`() {
        val rooms = rooms()
        assertEquals(listOf("KITCHEN", "Bedroom 2", "Bedroom 3"), rooms.map { it.label.en })
        val labels = rooms.flatMap { it.items }.map { it.label.en to it.label.text("zh") }
        assertEquals(listOf("KIT-ROOM-01", "KIT-BENCH-01", "BED-WALL-01").map { it to "zh $it" }, labels)
        assertEquals(InspectionItemSnapshot("KIT-BENCH-01", "POOR", "worn", "DAMAGE"), rooms[0].items[1].snapshot)
        assertEquals(listOf("p" to "1.2.01"), rooms[0].items[1].photos.map { it.id to it.reference })
        assertEquals(listOf("r" to "4.R.01"), rooms[2].photos.map { it.id to it.reference })
    }

    @Test
    fun `an item without Chinese text is read with its English name`() {
        for (blank in listOf("", " ")) {
            sql("UPDATE check_item_def SET text_zh = '$blank' WHERE stable_id = 'KIT-BENCH-01'")
            val label = runCatching { rooms().first().items[1].label }.getOrNull()
            assertEquals("KIT-BENCH-01" to emptyMap(), label?.let { it.en to it.translations })
        }
    }

    @Test
    fun `an item with a deleted definition and a room without a declaration keep their place and their name`() {
        val before = rooms()
        assertEquals(3, before.size)
        sql("UPDATE check_item_def SET deleted_at = 1 WHERE stable_id IN ('KIT-BENCH-01', 'OLD')")
        sql("UPDATE check_item_def SET stable_id = 'KIT-ROOM-01' WHERE stable_id = 'OLD'") // a deleted row beside the active one
        assertEquals(before, rooms())
        sql("DELETE FROM template_room_def")
        assertEquals(before, rooms())
        sql("UPDATE check_item_def SET deleted_at = CASE stable_id WHEN 'BED-WALL-01' THEN 1 END WHERE stable_id != 'KIT-ROOM-01'")
        assertEquals(before, rooms())
    }

    @Test
    fun `the declarations order the rooms before the items do, deleted ones too, and a room unknown to the template is last`() {
        sql("UPDATE check_item_def SET sort = -1 WHERE room = 'BEDROOM'")
        sql("UPDATE template_room_def SET deleted_at = 1")
        listOf("SHED", "ATTIC").forEach { photo(it, room(it, 1)) }
        assertEquals(listOf("KITCHEN", "Bedroom 2", "Bedroom 3", "ATTIC", "SHED"), rooms().map { it.label.en })
        sql("INSERT INTO template_room_def SELECT 'new', template_version_id, room_key, repeatable, -1, 1, 1, NULL FROM template_room_def WHERE room_key = 'BEDROOM'")
        assertEquals("Bedroom 2", rooms().first().label.en) // the active declaration wins over the deleted one
    }
}
