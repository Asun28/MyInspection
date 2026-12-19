package nz.myinspection.core.capture

import app.cash.sqldelight.db.*
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.EvidenceGap.*
import nz.myinspection.core.db.*
import kotlin.test.*

/** Issue #611: the missing evidence of a draft, one target per item in walk order, from one snapshot. */
class MissingEvidenceTest {
    private val uuid = Uuid7Generator()
    private var queries = 0
    private lateinit var conn: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var repo: InspectionRepository
    private lateinit var property: String
    private lateinit var template: String

    @BeforeTest fun setUp() {
        conn = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(object : SqlDriver by conn {
            override fun <R> executeQuery(identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                binders: (SqlPreparedStatement.() -> Unit)?) = conn.executeQuery(identifier, sql, mapper, parameters, binders).also { queries++ }
        })
        repo = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }
    @AfterTest fun tearDown() = conn.close()

    private fun draft(policy: ItemPhotoPolicy) = repo.createInspection("ROUTINE", property, null, template, CaptureTestFixtures.NOW, photoPolicy = policy)
    private fun CreatedInspection.rate(room: String, id: String, status: String, note: String? = null) = repo.setItemStatus(inspectionId, room, id, status, note)
    private fun CreatedInspection.photo(room: String, stableId: String? = null) = CaptureTestFixtures.insertRoomPhoto(db, uuid, room,
        stableId?.let { db.inspectionItemQueries.selectActiveByRoomAndStableId(inspectionId, room, it).executeAsOne().id })

    private fun CreatedInspection.targets() = repo.missingEvidence(inspectionId).targets.map { Triple(it.roomInstanceId, it.stableId, it.gaps) }

    @Test fun `the issue draft lists 2 items with 3 gaps and leads from the bench photo to its note to the bedroom status`() {
        val c = draft(ItemPhotoPolicy.ADVERSE_ONLY)
        val (kitchen, bedroom) = c.roomInstanceIds
        c.rate(kitchen, "KIT-ROOM-01", "GOOD")
        assertEquals(Triple(kitchen, "KIT-ROOM-01", listOf(ROOM_PHOTO)), c.targets().first())
        c.photo(kitchen)
        c.rate(kitchen, "KIT-BENCH-01", "FAIR")
        assertEquals(mapOf(PHOTO to 1, NOTE to 1, STATUS to 1), repo.missingEvidence(c.inspectionId).gapCounts)
        val wall = Triple(bedroom, "BED-WALL-01", listOf(STATUS))
        assertEquals(listOf(Triple(kitchen, "KIT-BENCH-01", listOf(PHOTO, NOTE)), wall), c.targets())
        c.photo(kitchen, "KIT-BENCH-01")
        assertEquals(listOf(Triple(kitchen, "KIT-BENCH-01", listOf(NOTE)), wall), c.targets())
        c.rate(kitchen, "KIT-BENCH-01", "FAIR", "chipped")
        assertEquals(listOf(wall), c.targets())
        c.rate(bedroom, "BED-WALL-01", "GOOD")
        assertEquals(emptyList(), c.targets())
    }

    @Test fun `two bedrooms keep their own wall target in walk order and a NOT_APPLICABLE or suppressed wall has none`() {
        repo.setRepeatableRoomCount(property, "BEDROOM", 2)
        val c = draft(ItemPhotoPolicy.EVERY_RATED_ITEM)
        val (kitchen, bedroom1, bedroom2) = c.roomInstanceIds
        val kitchenTargets = listOf(Triple(kitchen, "KIT-ROOM-01", listOf(STATUS, ROOM_PHOTO)), Triple(kitchen, "KIT-BENCH-01", listOf(STATUS)))
        val walls = listOf(Triple(bedroom1, "BED-WALL-01", listOf(STATUS)), Triple(bedroom2, "BED-WALL-01", listOf(STATUS)))
        assertEquals(kitchenTargets + walls, c.targets())
        c.rate(bedroom2, "BED-WALL-01", "GOOD")
        c.rate(bedroom1, "BED-WALL-01", "NOT_APPLICABLE")
        assertEquals(kitchenTargets + Triple(bedroom2, "BED-WALL-01", listOf(PHOTO)), c.targets())
        repo.setItemSuppression(property, "BED-WALL-01", true)
        assertEquals(kitchenTargets, c.targets())
    }

    @Test fun `missingEvidence runs as many queries as missingPhotos and one more than missingNotes, and refuses an unknown id`() {
        val id = draft(ItemPhotoPolicy.EVERY_RATED_ITEM).inspectionId
        fun cost(read: () -> Any) = queries.let { before -> read(); queries - before }
        val n = cost { repo.missingEvidence(id) }
        assertEquals(listOf(n, n - 1), listOf(cost { repo.missingPhotos(id) }, cost { repo.missingNotes(id) }))
        assertFailsWith<IllegalStateException> { repo.missingEvidence("no-such-inspection") }
    }
}
