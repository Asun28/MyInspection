package nz.myinspection.core.report.exporting

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.backup.format.sha256Of
import nz.myinspection.core.db.*
import nz.myinspection.core.report.Audience.LANDLORD
import nz.myinspection.core.report.html.ReportHtmlFixtures
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

/** ReportPublisher on real files and real SQLite. A call of publish without PDF text fails when the writer is called. */
class ReportPublisherTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var root: File
    private lateinit var assembly: ApplicationAssembly
    private val fingerprint = ReportHtmlFixtures.content(LANDLORD).semanticFingerprint

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        root = Files.createTempDirectory("report-publisher").toFile()
        assembly = assertIs<AssemblyResult.Ready>(
            ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { 9 }, Uuid7Generator())).assembly
    }

    @AfterTest fun tearDown() { driver.close(); root.deleteRecursively() }

    private fun publish(pdf: String?, privatePhotos: Boolean = false, afterWrite: () -> Unit = {}) =
        ReportPublisher(assembly, root).publish(ReportHtmlFixtures.content(LANDLORD, privatePhotos), MEDIUM) {
            it.write((pdf ?: fail("written")).toByteArray()); afterWrite() }
    private fun receipts() = assembly.database.reportInterchangeQueries.selectFormatExportReceiptsByInspection("insp-0001").executeAsList()

    @Test
    fun `a report gets one receipt and an artifact that agree with its file`() {
        val artifact = assertIs<VerifiedReportArtifact>(publish("%PDF-a"))
        val receipt = receipts().single()
        assertTrue(fingerprint in receipt.rel_path)
        assertEquals(sha256Of(File(root, receipt.rel_path).readBytes()), receipt.content_hash)
        assertEquals(listOf<Any>("LANDLORD", "MEDIUM", "PDF", 6L, 9L), receipt.run { listOf(audience, quality, format, byte_size, exported_at) })
        assertEquals(listOf(receipt.inspection_id, LANDLORD, MEDIUM, fingerprint, receipt.content_hash, 6L, receipt.rel_path),
            artifact.run { listOf(inspectionId, audience, quality, semanticFingerprint, sha256, byteSize, relPath) })
    }

    @Test
    fun `a receipt of the inspection and a receipt that names the path each stop a report before its file is replaced`() {
        val artifact = assertIs<VerifiedReportArtifact>(publish("%PDF-a"))
        assertEquals(ReportExport.ReceiptTaken, publish(null, privatePhotos = true))
        driver.execute(null, "UPDATE report_export_receipt SET inspection_id = 'another'", 0)
        assertEquals(ReportExport.ReceiptTaken, publish(null))
        assertEquals("%PDF-a", File(root, artifact.relPath).readText())
    }

    @Test
    fun `a failed write and a closed gate store no receipt`() {
        assertFailsWith<AssertionError> { publish(null) }
        assembly.retire()
        assertEquals(ReportExport.Unavailable, publish("%PDF-a"))
        assertEquals(0, receipts().size)
    }

    @Test
    fun `a second publisher waits until the first one has stored its receipt`() {
        var second: ReportExport? = null
        val other = thread(start = false) { second = publish("%PDF-b") }
        val until = System.nanoTime() + 10_000_000_000
        assertIs<VerifiedReportArtifact>(publish("%PDF-a") {
            other.start()
            while (other.isAlive && other.state != Thread.State.BLOCKED && System.nanoTime() < until) Thread.onSpinWait()
        })
        other.join()
        assertEquals(ReportExport.ReceiptTaken, second)
    }
}
