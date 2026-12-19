package nz.myinspection.core.capture

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.template.TemplateLoader
import nz.myinspection.core.template.TemplateStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Issue #607: one Routine v2 snapshot reads property_item_override once and sees each suppression change. */
class SnapshotReadCostTest {
    private lateinit var conn: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var repo: InspectionRepository
    private lateinit var version: String
    private val uuid = Uuid7Generator()
    private val clock = ClockMs { CaptureTestFixtures.NOW }
    private var overrideReads = 0

    @BeforeTest fun setUp() {
        conn = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(object : SqlDriver by conn {
            override fun <R> executeQuery(
                identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                binders: (SqlPreparedStatement.() -> Unit)?,
            ): QueryResult<R> {
                if ("FROM property_item_override" in sql) overrideReads++
                return conn.executeQuery(identifier, sql, mapper, parameters, binders)
            }
        })
        repo = InspectionRepository(db, uuid, clock)
        version = checkNotNull(javaClass.getResourceAsStream("/routine-v2.json"))
            .use { TemplateStore(db, uuid, clock).persist(TemplateLoader.load(it)) }
    }

    @AfterTest fun tearDown() = conn.close()

    /** The override reads of one call, and its result. */
    private fun <T> counted(call: () -> T): Pair<Int, T> {
        overrideReads = 0
        val result = call()
        return overrideReads to result
    }

    private fun draft(property: String, policy: ItemPhotoPolicy = ItemPhotoPolicy.ADVERSE_ONLY) =
        repo.createInspection("ROUTINE", property, null, version, CaptureTestFixtures.NOW, photoPolicy = policy)

    private fun items(inspectionId: String) = repo.walkProgress(inspectionId).rooms.sumOf { it.totalItems }

    @Test fun `each snapshot entry point reads the overrides once and keeps the repeated room order`() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        repo.setRepeatableRoomCount(property, "BEDROOM", 2)
        val created = draft(property, ItemPhotoPolicy.EVERY_RATED_ITEM)
        val id = created.inspectionId

        val (progressReads, progress) = counted { repo.walkProgress(id) }
        val reads = listOf(
            progressReads,
            counted { repo.missingPhotos(id) }.first,
            counted { repo.missingNotes(id) }.first,
            counted { repo.photoRunItems(id, created.roomInstanceIds.first()) }.first,
        )

        assertEquals(listOf(1, 1, 1, 1), reads, "override reads of walkProgress, missingPhotos, missingNotes, photoRunItems")
        assertEquals(
            listOf("LOUNGE", "KITCHEN-DINING", "BATHROOM", "LAUNDRY", "BEDROOM 1", "BEDROOM 2", "GENERAL", "EXTERIOR", "HALLWAY"),
            progress.rooms.map { it.displayLabel },
        )
        assertEquals(101, progress.rooms.sumOf { it.totalItems })
    }

    @Test fun `a suppression and a restore between calls show in the next snapshot of that property only`() {
        val (a, b) = List(2) { DbTestFixtures.insertProperty(db, uuid) }
        val draftA = draft(a).inspectionId
        val draftB = draft(b).inspectionId
        assertEquals(1 to 92, counted { items(draftA) })

        repo.setItemSuppression(a, "GEN-BIN-01", suppressed = true)
        assertEquals(listOf(1 to 91, 1 to 92), listOf(draftA, draftB).map { counted { items(it) } })

        repo.setItemSuppression(a, "GEN-BIN-01", suppressed = false)
        assertEquals(1 to 92, counted { items(draftA) })
    }

    @Test fun `undeclared legacy rooms keep the order of their first active item in one read`() {
        val legacy = DbTestFixtures.insertTemplateVersion(db, uuid)
        CaptureTestFixtures.insertTemplateRoomDef(db, uuid, legacy, roomKey = "KITCHEN", repeatable = false, sort = 0)
        listOf("kitchen.item" to "KITCHEN", "attic.old" to "ATTIC", "bedroom.item" to "BEDROOM", "attic.item" to "ATTIC")
            .forEachIndexed { sort, (stableId, room) ->
                CaptureTestFixtures.insertCheckItemDef(db, uuid, legacy, stableId, room, sort = sort.toLong())
            }
        val property = DbTestFixtures.insertProperty(db, uuid)
        repo.setItemSuppression(property, "attic.old", suppressed = true)
        val id = repo.createInspection("ROUTINE", property, null, legacy, CaptureTestFixtures.NOW).inspectionId

        assertEquals(1 to listOf("KITCHEN", "BEDROOM", "ATTIC"), counted { repo.walkProgress(id).rooms.map { it.roomKey } })
    }
}
