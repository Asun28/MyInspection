package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.CompletenessPort
import nz.myinspection.core.finalize.CompletenessResult
import nz.myinspection.core.finalize.FinalizeOutcome
import nz.myinspection.core.finalize.FinalizeTestFixtures
import nz.myinspection.core.finalize.MissingItem
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The finalize command through the assembly, on a real in-memory SQLite database with the full schema. */
class FinalizeCommandUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var assembly: ApplicationAssembly
    private val uuid = Uuid7Generator()
    private val clockMs = NOW + 500

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        val ready = ApplicationAssembly.assemble(emptyList(), { db }, ClockMs { clockMs }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
    }
    @AfterTest fun tearDown() = driver.close()
    private fun complete() = FinalizeTestFixtures.buildMinimalCompleteInspection(db, uuid)
    private fun row(id: String) = db.inspectionQueries.selectById(id).executeAsOne()

    @Test
    fun `a complete draft finalizes with the assembly clock and the stored hash`() {
        val id = complete().inspectionId
        val outcome = assertIs<FinalizeCommandOutcome.Ran>(assembly.finalizer().finalize(id)).outcome
        val finalized = assertIs<FinalizeOutcome.Finalized>(outcome)
        assertEquals(clockMs, finalized.finalizedAt)
        assertEquals(row(id).data_hash, finalized.dataHash)
    }

    @Test
    fun `a write made before an incomplete verdict is rolled back with the whole transaction`() {
        val ready = complete()
        val before = row(ready.inspectionId)
        val noteBefore = db.inspectionItemQueries.selectById(ready.itemId).executeAsOne().note
        val writingPort = CompletenessPort {
            check(db.inspectionItemQueries.updateStatusIfDraft("GOOD", "written in the check", clockMs, ready.itemId).value == 1L)
            CompletenessResult(listOf(MissingItem(ready.roomInstanceId, "wall.paint")), emptyList())
        }
        val outcome = FinalizeCommandUseCase(assembly, writingPort).finalize(ready.inspectionId)
        assertIs<FinalizeOutcome.RejectedIncomplete>(assertIs<FinalizeCommandOutcome.Ran>(outcome).outcome)
        assertEquals(noteBefore, db.inspectionItemQueries.selectById(ready.itemId).executeAsOne().note)
        val after = row(ready.inspectionId)
        assertEquals(listOf(before.finalized_at, before.data_hash, before.updated_at),
            listOf(after.finalized_at, after.data_hash, after.updated_at))
    }

    @Test
    fun `finalized and unknown ids keep their existing finalize outcomes`() {
        val id = complete().inspectionId
        assertIs<FinalizeCommandOutcome.Ran>(assembly.finalizer().finalize(id))
        val hash = row(id).data_hash
        assertEquals(FinalizeCommandOutcome.Ran(FinalizeOutcome.RejectedAlreadyFinalized), assembly.finalizer().finalize(id))
        assertEquals(hash, row(id).data_hash)
        assertEquals(FinalizeCommandOutcome.Ran(FinalizeOutcome.RejectedNotFound), assembly.finalizer().finalize(uuid.next()))
    }

    @Test
    fun `a retired assembly returns unavailable and the inspection stays a draft`() {
        val id = complete().inspectionId
        assembly.retire()
        assertEquals(FinalizeCommandOutcome.Unavailable, assembly.finalizer().finalize(id))
        assertEquals("DRAFT", row(id).status)
    }
}
