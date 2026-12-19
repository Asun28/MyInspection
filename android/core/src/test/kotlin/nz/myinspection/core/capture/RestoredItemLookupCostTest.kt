package nz.myinspection.core.capture

import app.cash.sqldelight.db.*
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.*
import nz.myinspection.core.db.DbTestFixtures.NOW
import kotlin.test.*

/** Issue #634: restoring a suppressed item reads only the active drafts of its own property. */
class RestoredItemLookupCostTest {
    private val ids = Uuid7Generator()
    private val reads = mutableListOf<Int>() // the rows of each inspection read: a list size, 1 for one row, 0 for none
    private lateinit var conn: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var repo: InspectionRepository
    private lateinit var routine: String
    @BeforeTest fun setUp() {
        conn = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(object : SqlDriver by conn {
            override fun <R> executeQuery(
                identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int, binders: (SqlPreparedStatement.() -> Unit)?,
            ) = conn.executeQuery(identifier, sql, mapper, parameters, binders).also {
                if (Regex("""FROM inspection\b""").containsMatchIn(sql)) reads += (it.value as? List<*>)?.size ?: if (it.value == null) 0 else 1
            }
        })
        repo = InspectionRepository(db, ids, ClockMs { NOW })
        routine = CaptureTestFixtures.insertRoutineTemplate(db, ids)
    }

    @AfterTest fun tearDown() = conn.close()
    private fun finalized(propertyId: String, days: Long) = ids.next().also {
        val at = NOW + days * 86_400_000L
        db.inspectionQueries.insert(it, "ROUTINE", propertyId, null, routine, at, null, null, "FINALIZED", at, "hash-$it", at, at)
    }
    private fun suppressedDraft(propertyId: String): String {
        repo.setItemSuppression(propertyId, "BED-WALL-01", suppressed = true)
        return repo.createInspection("ROUTINE", propertyId, null, routine, NOW).inspectionId
    }
    private fun rooms(inspectionId: String) = db.roomInstanceQueries.selectByInspection(inspectionId).executeAsList().map { it.room_key }.sorted()

    /** Controls: a finalized Routine and a discarded draft of the same property, and a draft of another property. */
    @Test fun `the restore reads the two active drafts of its property whether another property has 0 or 999 finalized Routines`() {
        val other = DbTestFixtures.insertProperty(db, ids)
        val otherDraft = suppressedDraft(other)
        val seen = listOf(0, 999).map { extra ->
            repeat(extra) { finalized(other, -1L - it) }
            val property = DbTestFixtures.insertProperty(db, ids)
            finalized(property, -40)
            val discarded = suppressedDraft(property).also { db.inspectionQueries.discardDraft(NOW, it) }
            val drafts = List(2) { suppressedDraft(property) }
            reads.clear()
            repo.setItemSuppression(property, "BED-WALL-01", suppressed = false)
            Triple(reads.toList(), drafts.map(::rooms), rooms(discarded))
        }
        val expected = Triple(listOf(2), List(2) { listOf("BEDROOM", "KITCHEN") }, listOf("KITCHEN"))
        assertEquals(listOf(expected, expected), seen, "inspection rows read, rooms of each draft and of the discarded draft, with 0 and 999 other rows")
        assertEquals(listOf("KITCHEN"), rooms(otherDraft), "the draft of the other property gains no room")
    }
}
