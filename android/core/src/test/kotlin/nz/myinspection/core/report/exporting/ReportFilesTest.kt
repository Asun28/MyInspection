package nz.myinspection.core.report.exporting

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.backup.format.sha256Of
import nz.myinspection.core.media.StreamDigest

/** ReportFiles on a real temporary directory. */
class ReportFilesTest {
    private val path = "reports/prop-1/insp-1-tenant-medium.pdf"
    private val name = "insp-1-tenant-medium.pdf"
    private val bad = listOf("photos/prop-1/insp-1/x.jpg", "../$path", "reports/../insp-1-tenant-medium.pdf", "reports/prop-1/insp-1.pdf")
    private val digest = StreamDigest(sha256Of("%PDF-a".toByteArray()), 6)
    private lateinit var root: File
    private lateinit var files: ReportFiles

    @BeforeTest fun setUp() {
        root = Files.createTempDirectory("report-files-").toFile()
        files = ReportFiles(root)
    }

    @AfterTest fun tearDown() { root.deleteRecursively() }

    private fun write(text: String, relPath: String = path) = files.write(relPath) { it.write(text.toByteArray()) }
    private fun stored() = root.walk().filter { it.isFile }.associate { it.name to it.readText() }

    @Test
    fun `a report file holds its digest until one byte changes, the length changes or the file goes`() {
        val file = File(root, path).apply { parentFile.mkdirs() }
        file.writeText("%PDF-a")
        assertTrue(files.holds(path, digest))
        assertFalse(files.holds(path, digest.copy(sizeBytes = 7)), "the same hash with another size")
        for (other in listOf("%PDF-b", "%PDF-ab")) {
            file.writeText(other)
            assertFalse(files.holds(path, digest), other)
        }
        assertTrue(file.delete())
        assertFalse(files.holds(path, digest))
    }

    @Test
    fun `a path that is no report path and a directory at a report path are refused, and nothing is written`() {
        for (refused in bad) assertFailsWith<IllegalArgumentException>(refused) { files.holds(refused, digest) }
        assertEquals(emptyList(), root.list()!!.toList())
        File(root, path).mkdirs()
        assertFailsWith<IllegalStateException> { files.holds(path, digest) }
        assertEquals(emptyList(), File(root, path).list()!!.toList())
    }

    @Test
    fun `a written report is the only file and has the digest of its bytes, and a refused path gets no file`() {
        assertEquals(digest, write("%PDF-a"))
        assertEquals(mapOf(name to "%PDF-a"), stored())
        for (refused in bad) assertFailsWith<IllegalArgumentException>(refused) { write("%PDF-b", refused) }
        val folder = "reports/prop-1/insp-2-tenant-medium.pdf"
        File(root, folder).mkdirs()
        assertFailsWith<IllegalStateException> { write("%PDF-b", folder) }
        assertEquals(mapOf(name to "%PDF-a"), stored())
    }

    @Test
    fun `a failed write and bytes that are no PDF leave the earlier file as it was`() {
        write("%PDF-a")
        val failure = assertFailsWith<IllegalStateException> { files.write(path) { it.write(1); error("render") } }
        assertEquals("render", failure.message)
        assertEquals(mapOf(name to "%PDF-a"), stored())
        for (other in listOf("<html>", "%PDF_1", "%PDF")) {
            assertFails(other) { write(other) }
            assertEquals(mapOf(name to "%PDF-a"), stored(), other)
        }
    }

    @Test
    fun `what an interrupted write left is replaced, and the files of other reports stay`() {
        write("%PDF-old")
        val others = listOf("insp-1-tenant-high.pdf", "insp-1-tenant-high.pdf-9.tmp", "$name-9-tenant-medium.pdf-9.tmp")
        for (other in others) File(root, "reports/prop-1/$other").writeText("other")
        File(root, "$path-123.tmp").writeText("part")
        write("%PDF-new")
        assertEquals(others.associateWith { "other" } + (name to "%PDF-new"), stored())
    }

    @Test
    fun `a stale temporary entry that cannot be removed stops the write`() {
        write("%PDF-a")
        File(root, "$path-1.tmp").mkdirs()
        File(root, "$path-1.tmp/child").writeText("x") // a folder with a file in it cannot be deleted in one step
        assertFailsWith<IOException> { write("%PDF-b") }
        assertEquals(mapOf(name to "%PDF-a", "child" to "x"), stored())
    }
}
