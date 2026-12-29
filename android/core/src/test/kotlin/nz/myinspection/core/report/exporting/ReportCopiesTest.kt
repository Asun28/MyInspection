package nz.myinspection.core.report.exporting

import java.io.File
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience.TENANT
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

/** ReportCopies on a real temporary directory. */
class ReportCopiesTest {
    private val now = System.currentTimeMillis() // the file system gives a new copy its time
    private val hour = 3_600_000L
    private val path = "reports/prop-1/insp-1-tenant-medium.pdf"
    private val root = Files.createTempDirectory("report-copies-").toFile()
    private val folder = File(root, "reports/export/copies")

    @BeforeTest fun setUp() { File(root, path).apply { parentFile.mkdirs() }.writeText("%PDF-a") }
    @AfterTest fun tearDown() { root.deleteRecursively() }

    private fun artifact(text: String = "%PDF-a", relPath: String = path) =
        VerifiedReportArtifact("insp-1", TENANT, MEDIUM, "f", ContentHash.sha256Hex(text.toByteArray()), text.length.toLong(), relPath)
    private fun copy(artifact: VerifiedReportArtifact = artifact()) = ReportCopies(root) { now }.copy(artifact)
    private fun names() = folder.list().orEmpty().toSet()
    private fun File.old(hours: Long) = apply { parentFile.mkdirs(); writeText("x"); assertTrue(setLastModified(now - hours * hour)) }

    @Test
    fun `each copy has the bytes of the report under a random name, and the report stays`() {
        val copies = List(2) { assertNotNull(copy()) }
        for (file in copies) {
            assertEquals(listOf(folder, "%PDF-a"), listOf(file.parentFile, file.readText()))
            // Version 4: every other part is random. A version 7 name would show the time.
            assertTrue(Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\\.pdf").matches(file.name), file.name)
        }
        assertEquals(2, names().size)
        assertEquals("%PDF-a", File(root, path).readText())
    }

    @Test
    fun `a report that changed or is gone gives no copy, and a path that is no report path is refused`() {
        for (other in listOf("%PDF-b", "%PDF-ab")) assertNull(copy(artifact(other)), other)
        for (other in listOf("../$path", "photos/p/i/x.jpg", "reports/export/copies/x.pdf")) assertFailsWith<IllegalArgumentException>(other) { copy(artifact(relPath = other)) }
        assertNull(ReportCopies(root) { now }.copy(artifact()) { File(root, path).writeText("%PDF-b") }, "changed after it was opened")
        assertTrue(File(root, path).delete())
        assertNull(copy())
        assertEquals(emptySet(), names())
    }

    @Test
    fun `a new copy deletes the files here that are older than a day, and nothing else`() {
        val stay = mapOf("new.pdf" to 23L, "day.pdf" to 24L, "ahead.pdf" to -25L) // the last one: the clock was set back after that copy
        for ((name, hours) in stay + mapOf("old.pdf" to 25L, "old.pdf-1.tmp" to 25L)) File(folder, name).old(hours)
        val others = listOf(File(folder, "sub/inside.pdf"), File(root, "reports/export/insp-2-tenant-medium.pdf")).onEach { it.old(25) }
        assertTrue(others[0].parentFile.setLastModified(now - 25 * hour))
        val made = assertNotNull(copy())
        assertEquals(stay.keys + setOf("sub", made.name), names())
        assertTrue(others.all { it.isFile })
    }

    @Test
    fun `a folder for copies that leads elsewhere is refused, and nothing there is written or deleted`() {
        val kept = File(root, "outside/kept.pdf").old(25); folder.parentFile.mkdirs()
        if (File.separatorChar == '/') Files.createSymbolicLink(folder.toPath(), kept.parentFile.toPath())
        else assertEquals(0, ProcessBuilder("cmd", "/c", "mklink", "/J", folder.path, kept.parent).start().waitFor())
        assertFailsWith<IllegalStateException> { copy() }
        assertEquals(listOf("kept.pdf"), kept.parentFile.list()!!.toList())
        assertTrue(folder.delete())
    }
}
