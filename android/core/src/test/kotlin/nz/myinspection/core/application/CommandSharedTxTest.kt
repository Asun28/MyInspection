package nz.myinspection.core.application

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.FinalizeOutcome
import nz.myinspection.core.finalize.FinalizeTestFixtures
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** One statement: its SQL, whether it is a write, and the number of the outermost open transaction (0 when none). */
private data class Statement(val sql: String, val write: Boolean, val transaction: Int)

/** Records each statement; only a transaction that opens with none open gets a new outermost number. */
private class RecordingDriver(private val delegate: SqlDriver, private val log: MutableList<Statement>) : SqlDriver by delegate {
    private var outermost = 0
    private fun record(sql: String, write: Boolean) =
        log.add(Statement(sql, write, if (delegate.currentTransaction() == null) 0 else outermost))
    override fun execute(identifier: Int?, sql: String, parameters: Int, binders: (SqlPreparedStatement.() -> Unit)?): QueryResult<Long> =
        record(sql, true).let { delegate.execute(identifier, sql, parameters, binders) }
    override fun <R> executeQuery(identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                                  binders: (SqlPreparedStatement.() -> Unit)?): QueryResult<R> =
        record(sql, false).let { delegate.executeQuery(identifier, sql, mapper, parameters, binders) }
    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        if (delegate.currentTransaction() == null) outermost++
        return delegate.newTransaction()
    }
}

/** The room save and finalize commands of one assembly, whose database factory opens a new database on every call. */
class CommandSharedTxTest {
    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private val log = mutableListOf<Statement>()
    private val uuid = Uuid7Generator()
    private val recheckRead = Regex("FROM (property|tenancy)\\s+WHERE id = \\? AND deleted_at IS NULL")
    private lateinit var assembly: ApplicationAssembly
    private lateinit var db: MyInspectionDatabase
    private lateinit var property: String
    private lateinit var template: String
    private lateinit var inspection: String
    private lateinit var room: String

    private fun openDatabase(): MyInspectionDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { drivers.add(it) }
        MyInspectionDatabase.Schema.create(driver)
        return MyInspectionDatabase(RecordingDriver(driver, log))
    }

    /** A draft with an active tenancy and one bedroom; its only item, wall.paint, has no answer yet. */
    @BeforeTest
    fun setUp() {
        val ready = ApplicationAssembly.assemble(emptyList(), ::openDatabase, ClockMs { NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        db = assembly.database
        property = DbTestFixtures.insertProperty(db, uuid)
        template = DbTestFixtures.insertTemplateVersion(db, uuid)
        FinalizeTestFixtures.insertCheckItemDef(db, uuid, template, "wall.paint")
        val tenancy = FinalizeTestFixtures.insertTenancy(db, uuid, property, startMs = NOW)
        inspection = DbTestFixtures.insertDraftInspection(db, uuid, property, template, tenancy)
        room = DbTestFixtures.insertRoomInstance(db, uuid, inspection)
    }
    @AfterTest // TestNG keeps one instance for all methods, so each test starts with no driver and no record.
    fun tearDown() { drivers.forEach { it.close() }; drivers.clear(); log.clear() }

    private fun save(roomId: String = room) =
        assembly.roomSaver().save(RoomSave(inspection, roomId, listOf(ItemAnswer("wall.paint", "GOOD", null))))
    private fun finalize() = assembly.finalizer().finalize(inspection)
    /** Runs [command] and returns its result with the statements it ran. */
    private fun <T> recorded(command: () -> T): Pair<T, List<Statement>> =
        log.size.let { from -> command() to log.subList(from, log.size).toList() }
    private fun totalChanges(): Long =
        drivers[0].executeQuery(null, "SELECT total_changes()", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    /** Asserts that [command] returns [expected] and changes no row of the connection, rolled-back changes included. */
    private fun assertRejectedUnchanged(expected: Any, command: () -> Any) {
        val before = totalChanges()
        assertEquals(expected, command())
        assertEquals(before, totalChanges(), "the rejected command changed a row")
    }

    /** The property and tenancy recheck reads ran in the outermost transaction of the first write, the first before it. */
    private fun assertRecheckInWriteTransaction(command: String, statements: List<Statement>) {
        val firstWrite = statements.indexOfFirst { it.write }
        val transaction = statements[firstWrite].transaction.also { assertTrue(it > 0, "$command first write outside a transaction") }
        val reads = statements.withIndex().filter { !it.value.write && recheckRead.containsMatchIn(it.value.sql) }
        val tables = reads.map { recheckRead.find(it.value.sql)!!.groupValues[1] }.toSet()
        assertEquals(setOf("property", "tenancy"), tables, "$command recheck reads")
        assertTrue(reads.all { it.value.transaction == transaction }, "$command recheck outside its write transaction")
        assertTrue(reads.first().index < firstWrite, "$command wrote before its first recheck read")
    }

    @Test
    fun `a save and then a finalize of one assembly operate on one database`() {
        assertEquals(SaveOutcome.Saved, save())
        assertIs<FinalizeOutcome.Finalized>(assertIs<FinalizeCommandOutcome.Ran>(finalize()).outcome)
        assertEquals(1, drivers.size, "the database factory ran more than once")
    }

    @Test
    fun `each command reads the recheck in the transaction of its first write and before that write`() {
        val (saved, saveStatements) = recorded { save() }
        assertEquals(SaveOutcome.Saved, saved)
        assertRecheckInWriteTransaction("save", saveStatements)
        val (finalized, finalizeStatements) = recorded { finalize() }
        assertIs<FinalizeOutcome.Finalized>(assertIs<FinalizeCommandOutcome.Ran>(finalized).outcome)
        assertRecheckInWriteTransaction("finalize", finalizeStatements)
    }

    @Test
    fun `a recheck rejection of either command returns its typed rejection and changes no row`() {
        val foreignRoom = DbTestFixtures.insertRoomInstance(db, uuid, DbTestFixtures.insertDraftInspection(db, uuid, property, template))
        assertRejectedUnchanged(SaveOutcome.Rejected(SaveRejection.Draft(DraftRejection.ROOM_NOT_IN_INSPECTION))) { save(foreignRoom) }
        assertEquals(SaveOutcome.Saved, save())
        drivers[0].execute(null, "UPDATE property SET deleted_at = $NOW WHERE id = '$property'", 0)
        assertRejectedUnchanged(FinalizeCommandOutcome.Rejected(DraftRejection.PROPERTY_INACTIVE)) { finalize() }
    }
}
