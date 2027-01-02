package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.*
import nz.myinspection.core.capture.CaptureTestFixtures.RENTAL_STATUSES
import nz.myinspection.core.capture.EvidenceGap.*
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.*

/** The capture read of the assembly on real SQLite. */
class CaptureReadsTest {
    private val ids = Uuid7Generator()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var repository: InspectionRepository
    private lateinit var property: String
    private lateinit var draft: String
    private lateinit var rooms: List<String>

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) },
            ClockMs { NOW }, ids)).assembly
        repository = InspectionRepository(assembly.database, ids, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(assembly.database, ids)
        val template = CaptureTestFixtures.insertRoutineTemplate(assembly.database, ids)
        repository.setRepeatableRoomCount(property, "BEDROOM", 2)
        driver.execute(null, "UPDATE check_item_def SET text_en = 'Text of ' || stable_id", 0)
        val created = repository.createInspection("ROUTINE", property, null, template, NOW + 5, photoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM)
        draft = created.inspectionId
        rooms = created.roomInstanceIds
    }

    @AfterTest fun tearDown() = driver.close()

    @Test fun `a draft reads its rooms in walk order, and each item with its text, its answer and its gaps`() {
        repository.setItemStatus(draft, rooms[0], "KIT-BENCH-01", "FAIR", null)
        repository.setItemStatus(draft, rooms[2], "BED-WALL-01", "POOR", "A crack")
        val read = assertNotNull(assembly.captureReads().draft(draft))
        assertEquals(CaptureDraft(draft, property, "ROUTINE", NOW + 5, ItemPhotoPolicy.EVERY_RATED_ITEM, read.rooms), read)
        assertEquals(rooms.zip(listOf("KITCHEN", "BEDROOM 1", "BEDROOM 2")), read.rooms.map { it.progress.roomInstanceId to it.progress.displayLabel })
        assertEquals(repository.walkProgress(draft).rooms, read.rooms.map { it.progress })
        assertEquals(listOf(
            CaptureItem("KIT-ROOM-01", "Text of KIT-ROOM-01", RENTAL_STATUSES, null, null, listOf(STATUS, ROOM_PHOTO), usesRoomPhoto = true),
            CaptureItem("KIT-BENCH-01", "Text of KIT-BENCH-01", RENTAL_STATUSES, "FAIR", null, listOf(PHOTO, NOTE)),
            CaptureItem("BED-WALL-01", "Text of BED-WALL-01", RENTAL_STATUSES, null, null, listOf(STATUS)),
            CaptureItem("BED-WALL-01", "Text of BED-WALL-01", RENTAL_STATUSES, "POOR", "A crack", listOf(PHOTO))), read.rooms.flatMap { it.items })
        CaptureTestFixtures.insertRoomPhoto(assembly.database, ids, rooms[0])
        val after = assertNotNull(assembly.captureReads().draft(draft)).rooms[0].items
        assertEquals(listOf(listOf(STATUS) to true, listOf(PHOTO, NOTE) to false), after.map { it.gaps to it.usesRoomPhoto })
    }

    @Test fun `an unknown, a finished and a discarded inspection give no draft`() {
        assertNull(assembly.captureReads().draft("unknown"))
        assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(draft))
        assertNull(assembly.captureReads().draft(draft))
        val next = repository.createInspection("ROUTINE", property, null, assembly.database.inspectionQueries.selectById(draft).executeAsOne().template_version_id, NOW)
        repository.setItemStatus(next.inspectionId, next.roomInstanceIds[1], "BED-WALL-01", "GOOD", null)
        val read = assertNotNull(assembly.captureReads().draft(next.inspectionId))
        assertEquals(ItemPhotoPolicy.ADVERSE_ONLY to emptyList(), read.photoPolicy to read.rooms[1].items.single().gaps)
        CaptureTestFixtures.finalize(assembly.database, next.inspectionId)
        assertNull(assembly.captureReads().draft(next.inspectionId))
    }
}
