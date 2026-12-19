package nz.myinspection.core.capture

import app.cash.sqldelight.db.*
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.*
import nz.myinspection.core.db.DbTestFixtures.NOW
import kotlin.test.*

/** Issue #617: createInspection finds the previous inspection in the finalized history of its own property. */
class PreviousLookupCostTest {
    private val ids = Uuid7Generator()
    private val day = 86_400_000L
    private val reads = mutableListOf<Int>() // the rows of each inspection read: a list size, 1 for one row, 0 for none
    private lateinit var conn: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var routine: String
    private lateinit var property: String
    @BeforeTest fun setUp() {
        conn = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(object : SqlDriver by conn {
            override fun <R> executeQuery(
                identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int, binders: (SqlPreparedStatement.() -> Unit)?,
            ) = conn.executeQuery(identifier, sql, mapper, parameters, binders).also {
                if (Regex("""FROM inspection\b""").containsMatchIn(sql)) reads += (it.value as? List<*>)?.size ?: if (it.value == null) 0 else 1
            }
        })
        routine = CaptureTestFixtures.insertRoutineTemplate(db, ids)
        property = DbTestFixtures.insertProperty(db, ids)
    }

    @AfterTest fun tearDown() = conn.close()
    private fun finalized(type: String, days: Long, propertyId: String = property, id: String = ids.next()) = id.also {
        val at = NOW + days * day
        db.inspectionQueries.insert(id, type, propertyId, null, routine, at, null, null, "FINALIZED", at, "hash-$id", at, at)
    }
    private fun create(type: String, template: String, tenancy: String?, days: Long = 0) =
        InspectionRepository(db, ids, ClockMs { NOW }).createInspection(type, property, tenancy, template, NOW + days * day)

    @Test fun `the lookup reads one inspection row whether another property has 0 or 999 finalized Routines`() {
        val previous = finalized("ROUTINE", -40)
        val other = DbTestFixtures.insertProperty(db, ids)
        val seen = listOf(0, 999).map { extra ->
            repeat(extra) { finalized("ROUTINE", -1L - it, other) }
            reads.clear()
            val created = create("ROUTINE", routine, null).inspectionId
            val read = reads.toList()
            db.inspectionQueries.discardDraft(NOW, created)
            read to db.inspectionQueries.selectById(created).executeAsOne().previous_inspection_id
        }
        assertEquals(listOf(listOf(1) to previous, listOf(1) to previous), seen, "inspection rows read and stored previous id, with 0 and 999 other rows")
    }

    /** Controls: ties at days -30 and -60, a newer Exit, draft and deleted Routine, a Routine at the same time and a later one. */
    @Test fun `the lookup keeps the strict earlier time, the type, the finalized active rows, the id tie-break and the baseline`() {
        val exit = CaptureTestFixtures.insertRoutineTemplate(db, ids, type = "EXIT")
        val ingoing = finalized("INGOING", -100)
        val tenancy = CaptureTestFixtures.insertTenancy(db, ids, property, baselineInspectionId = ingoing)
        listOf(-40L, 0L, 1L).forEach { finalized("ROUTINE", it) }
        listOf("tie-a", "tie-b").forEach { finalized("ROUTINE", -30, id = it) }
        // Kotlin String order puts U+E000 after U+10000 (a surrogate pair); SQLite BINARY order puts it before.
        listOf("\uE000", "\uD800\uDC00").forEach { finalized("ROUTINE", -60, id = it) }
        val exitBefore = finalized("EXIT", -20)
        DbTestFixtures.insertDraftInspection(db, ids, property, routine, now = NOW - 10 * day)
        conn.execute(null, "UPDATE inspection SET deleted_at = 1 WHERE id = ?", 1) { bindString(0, finalized("ROUTINE", -5)) }
        val created = listOf("ROUTINE" to 0L, "EXIT" to 0L, "ROUTINE" to -50L, "ROUTINE" to -70L)
            .map { (type, days) -> create(type, if (type == "EXIT") exit else routine, tenancy, days).inspectionId }
        val stored = created.map { db.inspectionQueries.selectById(it).executeAsOne().let { r -> r.previous_inspection_id to r.baseline_inspection_id } }
        assertEquals(listOf("tie-b", exitBefore, "\uE000", null).map { it to ingoing }, stored, "stored previous and baseline: Routine now, Exit now, Routine at -50 and -70")
    }
}
