package nz.myinspection.app.feature.report

import java.io.*
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.app.feature.report.ReportSaving.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience.TENANT
import nz.myinspection.core.report.exporting.*
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

class ReportSavingTest {
    private val part = " The file may hold a part of the report. The app doesn’t delete it."
    private fun failing(call: String, thrown: Throwable) = MemoryDocument { if (it == call) throw thrown }

    /** The answer for [document], after [before] got the stored report. After each try the private copy must be gone, and the stored report must stay. */
    private fun save(document: MemoryDocument, before: (File) -> Unit = {}): String {
        val root = Files.createTempDirectory("report-saving-").toFile()
        try {
            val report = File(root, "reports/p/i-tenant-medium.pdf").apply { parentFile.mkdirs(); writeText("%PDF-abc") }
            val artifact = VerifiedReportArtifact::class.java.constructors.single() // only core makes one, so the test takes the constructor from the class file
                .newInstance("i", TENANT, MEDIUM, "f", ContentHash.sha256Hex(report.readBytes()), report.length(), report.relativeTo(root).invariantSeparatorsPath) as VerifiedReportArtifact
            before(report)
            val kept = root.walk().filter { it.isFile }.toList()
            try { return ReportSaver(ReportCopies(root), document).save(artifact, "content://x/1") }
            finally { assertEquals(kept, root.walk().filter { it.isFile }.toList(), "files of the app") }
        } finally { root.deleteRecursively() }
    }

    @Test fun `the document gets the whole report and is read back`() {
        val calls = mutableListOf<String>(); val document = MemoryDocument { calls += it }
        assertEquals("Android took the whole report for the file you chose.", save(document))
        assertEquals("%PDF-abc" to "close 3", document.bytes.decodeToString() to calls.last())
    }

    @Test fun `each failure of the document has its text, and the user hears of a file that may hold a part`() {
        val full = IOException("write failed: ENOSPC (No space left on device)")
        for (call in listOf("write 2", "close 2")) assertEquals(FULL.text + part, save(failing(call, full)), call)
        assertEquals(ACCESS_DENIED.text, save(failing("open 1", SecurityException("content://x/1"))))
        for (call in listOf("open 2", "open 3")) assertEquals(ACCESS_DENIED.text + part, save(failing(call, SecurityException("content://x/1"))), call)
        assertEquals(UNAVAILABLE.text + part, save(failing("read 3", IOException("content://x/1"))))
        for (gone in 1..3) assertEquals(UNAVAILABLE.text + if (gone > 1) part else "", save(MemoryDocument(gone = gone)), "no stream at open $gone")
        val older = MemoryDocument("older".toByteArray()); assertEquals(NOT_EMPTY.text to "older", save(older) to older.bytes.decodeToString())
        lateinit var copies: File // the private copy is lost while the document is open
        assertEquals(NOT_PREPARED.text + part, save(MemoryDocument { if (it == "open 2") copies.listFiles()!!.forEach(File::delete) }) { copies = File(it.parentFile.parentFile, "export/copies") })
        assertFailsWith<OutOfMemoryError> { save(failing("write 2", OutOfMemoryError())) } // it ends the run, and the copy still goes
    }

    @Test fun `a provider that keeps only a part or other bytes is found`() {
        for (kept in listOf("%PDF-a", "%PDF-abd", "")) {
            lateinit var document: MemoryDocument; document = MemoryDocument { if (it == "open 3") document.bytes = kept.toByteArray() }
            assertEquals(NOT_WHOLE.text + part, save(document), "kept '$kept'")
        }
    }

    @Test fun `a report that changed, is gone or has no copy never reaches the document`() {
        val document = MemoryDocument()
        for (change in listOf<(File) -> Unit>({ it.writeText("%PDF-abd") }, { it.delete() })) assertEquals(REPORT_CHANGED.text, save(document, change))
        assertEquals(NOT_PREPARED.text, save(document) { File(it.parentFile.parentFile, "export").writeText("no folder") })
        assertEquals(emptyList(), document.uris)
    }
}
