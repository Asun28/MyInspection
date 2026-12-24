package nz.myinspection.core.report.exporting

import app.cash.sqldelight.db.*
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.*
import nz.myinspection.core.db.*
import nz.myinspection.core.finalize.CompletenessResult
import nz.myinspection.core.finalize.FinalizeInspectionUseCase
import nz.myinspection.core.finalize.FinalizeTestFixtures
import nz.myinspection.core.finalize.SupplementChainService
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.ReportContentAdapter
import nz.myinspection.core.report.ReportSupplement

/** FinalizedReports on real SQLite, over an inspection that the real finalize use case closed. */
class FinalizedReportsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var id: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        id = FinalizeTestFixtures.buildMinimalCompleteInspection(db, Uuid7Generator()).inspectionId
    }

    @AfterTest fun tearDown() = driver.close()

    private fun finalize() { FinalizeInspectionUseCase(db, { CompletenessResult(emptyList(), emptyList()) }, ClockMs { DbTestFixtures.NOW }).finalize(id) }
    private fun read(inspectionId: String = id) = FinalizedReports(db).read(inspectionId)

    @Test
    fun `a finalized inspection is read in one transaction and projects with its stored data hash and no import source`() {
        finalize()
        val transactions = mutableSetOf<Any?>() // the one that each query ran in, null for none
        val watched = object : SqlDriver by driver {
            override fun <R> executeQuery(identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int, binders: (SqlPreparedStatement.() -> Unit)?) =
                driver.executeQuery(identifier, sql, mapper, parameters, binders).also { transactions += driver.currentTransaction() }
        }
        val report = assertNotNull(FinalizedReports(MyInspectionDatabase(watched)).read(id))
        assertNotNull(transactions.single())
        assertNull(report.provenance)
        assertNull(report.snapshot.tenancyReference)
        val content = ReportContentAdapter().adapt(report.snapshot, Audience.TENANT)
        assertEquals(db.inspectionQueries.selectById(id).executeAsOne().data_hash, content.nativeIntegrity.dataHash)
    }

    @Test
    fun `supplements come in chain order, and an imported inspection carries the values of its receipt`() {
        finalize()
        var now = DbTestFixtures.NOW
        SupplementChainService(db, clock = { ++now }).run { addSupplement(id, "first"); addSupplement(id, "second") }
        val (source, manifest, mapping) = listOf("a", "b", "c").map { it.repeat(64) }
        db.reportInterchangeQueries.insertImportReceipt(id, source, 1, "DOCX-EXTRACT-1", manifest, "2026-09-08", "{}", mapping, now)
        val report = assertNotNull(read())
        assertEquals(listOf(ReportSupplement("S1", "first"), ReportSupplement("S2", "second")), report.snapshot.supplements)
        val origin = assertNotNull(report.provenance)
        assertEquals(listOf(source, manifest, mapping, "DOCX-EXTRACT-1", "2026-09-08"), listOf(origin.sourceSha256,
            origin.normalizedManifestSha256, origin.mappingReceiptSha256, origin.extractorVersion, origin.sourceReportDate))
    }

    @Test
    fun `a draft, a deleted row and an unknown id give null`() {
        assertNull(read())
        assertNull(read("no-such-inspection"))
        finalize()
        driver.execute(null, "UPDATE inspection SET deleted_at = 1 WHERE id = '$id'", 0)
        assertNull(read())
    }

    @Test
    fun `rows or supplements changed behind the finalize are refused`() {
        finalize()
        SupplementChainService(db).addSupplement(id, "first")
        driver.execute(null, "UPDATE supplement SET text = 'edited'", 0)
        assertFailsWith<IllegalStateException> { read() }
        driver.execute(null, "UPDATE supplement SET deleted_at = 1", 0)
        assertNotNull(read())
        driver.execute(null, "UPDATE inspection_item SET status = 'FAIR'", 0)
        assertFailsWith<IllegalStateException> { read() }
    }
}
