package nz.myinspection.core.report.exporting

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.backup.format.sha256Of
import nz.myinspection.core.db.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.Audience.LANDLORD
import nz.myinspection.core.report.Audience.TENANT
import nz.myinspection.core.report.html.ReportHtmlFixtures
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfExportQuality.HIGH
import nz.myinspection.core.report.pdf.PdfExportQuality.LOW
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

    private fun publish(pdf: String?, privatePhotos: Boolean = false, audience: Audience = LANDLORD, quality: PdfExportQuality = MEDIUM,
        afterWrite: () -> Unit = {}) =
        ReportPublisher(assembly, root).publish(ReportHtmlFixtures.content(audience, privatePhotos), quality) {
            it.write((pdf ?: fail("written")).toByteArray()); afterWrite() }
    private fun receipts(inspection: String = "insp-0001") =
        assembly.database.reportInterchangeQueries.selectFormatExportReceiptsByInspection(inspection).executeAsList()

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
    fun `a receipt of another inspection that names the path stops a report before its file is replaced`() {
        val artifact = assertIs<VerifiedReportArtifact>(publish("%PDF-a"))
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
        assertEquals(sha256Of("%PDF-a".toByteArray()), assertIs<VerifiedReportArtifact>(second).sha256)
    }

    @Test
    fun `an exact repeat gives the stored report without a write, and each audience and quality has its own`() {
        fun stored(export: ReportExport) = assertIs<VerifiedReportArtifact>(export).run { listOf(relPath, sha256, byteSize) }
        val first = stored(publish("%PDF-a"))
        assertEquals(first, stored(publish(null)))
        assertFailsWith<AssertionError> { publish(null, quality = HIGH) }
        assertEquals(first, stored(publish(null)))
        val high = stored(publish("%PDF-high", quality = HIGH))
        val tenant = stored(publish("%PDF-tenant", audience = TENANT))
        assertEquals(listOf("%PDF-a", "%PDF-high", "%PDF-tenant"), listOf(first, high, tenant).map { File(root, it[0] as String).readText() })
        assertEquals(setOf(first, high, tenant), receipts().map { listOf(it.rel_path, it.content_hash, it.byte_size) }.toSet())
        assembly.retire()
        assertEquals(ReportExport.Unavailable, publish("%PDF-low", quality = LOW))
        assertEquals(listOf(first, high, tenant),
            listOf(publish(null), publish(null, quality = HIGH), publish(null, audience = TENANT)).map(::stored))
    }

    @Test
    fun `a changed file and a lost file each stop a repeat before a write`() {
        val file = File(root, assertIs<VerifiedReportArtifact>(publish("%PDF-a")).relPath)
        file.writeText("%PDF-x")
        assertEquals(ReportExport.ReceiptTaken, publish(null))
        assertEquals("%PDF-x", file.readText())
        file.delete()
        assertEquals(ReportExport.ReceiptTaken, publish(null))
    }

    @Test
    fun `another content of a report gets its own file and the receipt, and the earlier file and receipt stay as proof`() {
        val first = assertIs<VerifiedReportArtifact>(publish("%PDF-a"))
        val earlier = receipts().single()
        val tenant = assertIs<VerifiedReportArtifact>(publish("%PDF-tenant", audience = TENANT))
        assertFails { publish(null, privatePhotos = true) }
        assertEquals(listOf(first.relPath, tenant.relPath) to 0, receipts().map { it.rel_path } to receipts("insp-0001#${earlier.id}").size)
        val second = assertIs<VerifiedReportArtifact>(publish("%PDF-b", privatePhotos = true))
        assertEquals(listOf(second.relPath to second.sha256, tenant.relPath to tenant.sha256), receipts().map { it.rel_path to it.content_hash })
        assertEquals(earlier.copy(inspection_id = "insp-0001#${earlier.id}"), receipts("insp-0001#${earlier.id}").single())
        assertEquals(listOf("%PDF-a", "%PDF-b"), listOf(first, second).map { File(root, it.relPath).readText() })
        // Each content again gives its own stored report, the superseded one too, until its file is gone.
        assertEquals(listOf(first.sha256, second.sha256), listOf(false, true).map { assertIs<VerifiedReportArtifact>(publish(null, it)).sha256 })
        File(root, first.relPath).delete()
        assertEquals(ReportExport.ReceiptTaken, publish(null))
        assembly.retire()
        assertEquals(ReportExport.Unavailable, publish("%PDF-c", privatePhotos = true, audience = TENANT))
        assertEquals(tenant.sha256, receipts().last().content_hash)
    }

    @Test
    fun `a receipt is not written while SQLite is still inside a transaction, and the next export adds it`() {
        publish("%PDF-a")
        val earlier = receipts().single()
        // As after a COMMIT that failed while the report was made: SQLite is inside, and the driver has no transaction.
        val failure = assertFails { publish("%PDF-b", privatePhotos = true) { driver.execute(null, "BEGIN IMMEDIATE", 0) } }
        assertContains(failure.message.orEmpty(), "within a transaction")
        assertEquals(listOf(earlier), receipts())
        driver.execute(null, "ROLLBACK", 0) // what the end of the process does
        assertEquals(assertIs<VerifiedReportArtifact>(publish("%PDF-b", privatePhotos = true)).relPath, receipts().single().rel_path)
    }

    @Test
    fun `a full disk at the receipt of another content is named and loses no proof, and the next export adds the receipt`() {
        val first = assertIs<VerifiedReportArtifact>(publish("%PDF-a"))
        val earlier = receipts().single()
        // ROLLBACK ends an open transaction, as SQLite can do on a full disk.
        driver.execute(null, "CREATE TRIGGER full BEFORE INSERT ON report_export_receipt BEGIN SELECT RAISE(ROLLBACK, 'disk is full'); END", 0)
        assertContains(assertFails { publish("%PDF-b", privatePhotos = true) }.message.orEmpty(), "disk is full")
        assertEquals(first.sha256, assertIs<VerifiedReportArtifact>(publish(null)).sha256)
        driver.execute(null, "DROP TRIGGER full", 0)
        assertEquals(assertIs<VerifiedReportArtifact>(publish("%PDF-b", privatePhotos = true)).relPath, receipts().single().rel_path)
        assertEquals(earlier.copy(inspection_id = "insp-0001#${earlier.id}"), receipts("insp-0001#${earlier.id}").single())
    }
}
