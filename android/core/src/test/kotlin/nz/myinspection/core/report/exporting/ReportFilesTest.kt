package nz.myinspection.core.report.exporting

import java.io.File
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.backup.format.sha256Of
import nz.myinspection.core.media.StreamDigest

/** ReportFiles on a real temporary directory. */
class ReportFilesTest {
    private val path = "reports/prop-1/insp-1-tenant-medium.pdf"
    private val digest = StreamDigest(sha256Of("%PDF-a".toByteArray()), 6)
    private lateinit var root: File
    private lateinit var files: ReportFiles

    @BeforeTest fun setUp() {
        root = Files.createTempDirectory("report-files-").toFile()
        files = ReportFiles(root)
    }

    @AfterTest fun tearDown() { root.deleteRecursively() }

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
        val bad = listOf("photos/prop-1/insp-1/x.jpg", "../$path", "reports/../insp-1-tenant-medium.pdf", "reports/prop-1/insp-1.pdf")
        for (refused in bad) assertFailsWith<IllegalArgumentException>(refused) { files.holds(refused, digest) }
        assertEquals(emptyList(), root.list()!!.toList())
        File(root, path).mkdirs()
        assertFailsWith<IllegalStateException> { files.holds(path, digest) }
        assertEquals(emptyList(), File(root, path).list()!!.toList())
    }
}
