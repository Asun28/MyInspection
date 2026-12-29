package nz.myinspection.app.feature.report

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience.*
import nz.myinspection.core.report.exporting.*
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM
import org.w3c.dom.Element
import org.xml.sax.SAXParseException

class ReportLinksTest {
    /** The root of a list of paths. As in the manifest check of build.gradle.kts, a DOCTYPE is refused, because it can name a file or an address for the parser to read. */
    private fun paths(xml: InputStream) = DocumentBuilderFactory.newInstance().apply { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        .newDocumentBuilder().parse(xml).documentElement

    /** The provider shares what the file names, so the test makes a real copy of core and looks for its folder there. */
    @Test
    fun `the provider shares the folder of the copies and nothing else`() {
        val root = Files.createTempDirectory("report-links-").toFile()
        try {
            val report = File(root, "reports/p/i-tenant-medium.pdf").apply { parentFile.mkdirs(); writeText("%PDF-a") }
            val artifact = VerifiedReportArtifact::class.java.constructors.single() // only core makes one, so the test takes the constructor from the class file
                .newInstance("i", TENANT, MEDIUM, "f", ContentHash.sha256Hex(report.readBytes()), report.length(), report.relativeTo(root).invariantSeparatorsPath) as VerifiedReportArtifact
            val folder = ReportCopies(root).copy(artifact)!!.parentFile.relativeTo(root).invariantSeparatorsPath
            val shared = paths(File("src/main/res/xml/report_copies.xml").inputStream()).childNodes
            val rows = (0 until shared.length).mapNotNull { shared.item(it) as? Element }.map { listOf(it.tagName, it.getAttribute("name"), it.getAttribute("path")) }
            assertEquals(listOf(listOf("files-path", "copies", "$folder/")), rows)
            assertFailsWith<SAXParseException> { paths("<!DOCTYPE paths><paths/>".byteInputStream()) }
        } finally { root.deleteRecursively() }
    }

    @Test
    fun `the name for the other app has the type, the New Zealand day and the reader`() {
        val evening = 1_798_401_600_000 // 2026-12-27T20:00Z, which is 09:00 on the next day in New Zealand
        assertEquals("Routine inspection 2026-12-28, tenant report.pdf", reportFileName("Routine inspection", evening, TENANT))
        assertEquals("Exit inspection 2026-12-28, landlord report.pdf", reportFileName("Exit inspection", evening, LANDLORD))
    }
}
