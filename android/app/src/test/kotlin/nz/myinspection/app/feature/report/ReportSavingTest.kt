package nz.myinspection.app.feature.report

import java.io.*
import java.nio.file.Files
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.app.feature.report.ReportSaving.*
import nz.myinspection.core.application.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.Audience.TENANT
import nz.myinspection.core.report.exporting.*
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

class ReportSavingTest {
    private val part = " The file may hold a part of the report. The app doesn’t delete it."
    private val none = " The app wrote nothing to the file you chose. If the file is empty, you can delete it."
    private val stopped = "The app couldn’t save the report. The file you chose may hold a part of it. Try again with a new file name."
    private fun failing(call: String, thrown: Throwable) = MemoryDocument { if (it == call) throw thrown }

    /** Only core makes these classes, so the test takes their constructor from the class file. */
    private inline fun <reified T> core(vararg values: Any): T = T::class.java.constructors.single().newInstance(*values) as T

    /** The answer for [document], after [before] got the stored report. After each try the private copy must be gone, and the stored report must stay. */
    private fun save(document: MemoryDocument, before: (File) -> Unit = {}): String {
        val root = Files.createTempDirectory("report-saving-").toFile()
        try {
            val report = File(root, "reports/p/i-tenant-medium.pdf").apply { parentFile.mkdirs(); writeText("%PDF-abc") }
            val artifact = core<VerifiedReportArtifact>("i", TENANT, MEDIUM, "f", ContentHash.sha256Hex(report.readBytes()), report.length(), report.relativeTo(root).invariantSeparatorsPath)
            before(report)
            val kept = root.walk().filter { it.isFile }.toList()
            try { return ReportExports { _, _, _ -> core<ReportExportOutcome.AlreadyThere>(artifact) }.saveTo("content://x/1", "i", TENANT, ReportSaver(ReportCopies(root), document)) }
            finally { assertEquals(kept, root.walk().filter { it.isFile }.toList(), "files of the app") }
        } finally { root.deleteRecursively() }
    }

    @Test fun `the document gets the whole report and is read back`() {
        val calls = mutableListOf<String>(); val document = MemoryDocument { calls += it }
        assertEquals("Android took the whole report for the file you chose.", save(document))
        assertEquals("%PDF-abc" to "close 3", document.bytes.decodeToString() to calls.last())
    }

    @Test fun `only a report that core verified again is saved, and the page hears when core gives none`() {
        val document = MemoryDocument(); val asked = mutableListOf<Any>()
        fun saved(answer: () -> ReportExportOutcome) = ReportExports { id, audience, _ -> asked += id to audience; answer() }.saveTo("content://x/1", "i", TENANT, ReportSaver(ReportCopies(File("no-folder")), document)).let { it to isRefusal(it) }
        assertEquals("The app couldn’t verify the report again, so it didn’t save it.$none" to true, saved { ReportExportOutcome.TakenByEarlier })
        for (error in listOf(IOException("the database"), OutOfMemoryError())) assertEquals("The app couldn’t prepare the report, so it didn’t save it.$none" to false, saved { throw error })
        assertFailsWith<CancellationException> { saved { throw CancellationException() } } // the user left the page: no text
        assertEquals(List<Any>(4) { "i" to TENANT } to emptyList<String>(), asked to document.uris)
        assertEquals(emptyList(), listOf(TAKEN.text, NOT_EMPTY.text, NOT_PREPARED.text + none, ACCESS_DENIED.text + none, FULL.text + part, stopped).filter(::isRefusal))
    }

    @Test fun `each failure of the document has its text, and the user hears of a file that may hold a part`() {
        val full = IOException("write failed: ENOSPC (No space left on device)")
        for (call in listOf("write 2", "close 2")) assertEquals(FULL.text + part, save(failing(call, full)), call)
        assertEquals(UNAVAILABLE.text + part, save(failing("close 2", Exception("fsync failed: EIO")))) // a failed sync is an ErrnoException, no IOException
        assertEquals(ACCESS_DENIED.text + none, save(failing("open 1", SecurityException("content://x/1"))))
        for (call in listOf("open 2", "open 3")) assertEquals(ACCESS_DENIED.text + part, save(failing(call, SecurityException("content://x/1"))), call)
        assertEquals(UNAVAILABLE.text + part, save(failing("read 3", IOException("content://x/1"))))
        for (gone in 1..3) assertEquals(UNAVAILABLE.text + if (gone > 1) part else none, save(MemoryDocument(gone = gone)), "no stream at open $gone")
        val older = MemoryDocument("older".toByteArray()); assertEquals(NOT_EMPTY.text to "older", save(older) to older.bytes.decodeToString())
        lateinit var copies: File // the private copy is lost while the document is open
        assertEquals(NOT_PREPARED.text + part, save(MemoryDocument { if (it == "open 2") copies.listFiles()!!.forEach(File::delete) }) { copies = File(it.parentFile.parentFile, "export/copies") })
        assertEquals(stopped, save(failing("write 2", OutOfMemoryError())))
    }

    @Test fun `a provider that keeps only a part or other bytes is found`() {
        for (kept in listOf("%PDF-a", "%PDF-abd", "")) {
            lateinit var document: MemoryDocument; document = MemoryDocument { if (it == "open 3") document.bytes = kept.toByteArray() }
            assertEquals(NOT_WHOLE.text + part, save(document), "kept '$kept'")
        }
    }

    @Test fun `a report that changed, is gone or has no copy never reaches the document`() {
        val document = MemoryDocument()
        for (change in listOf<(File) -> Unit>({ it.writeText("%PDF-abd") }, { it.delete() })) assertEquals(REPORT_CHANGED.text + none to true, save(document, change).let { it to isRefusal(it) })
        assertEquals(NOT_PREPARED.text + none, save(document) { File(it.parentFile.parentFile, "export").writeText("no folder") })
        assertEquals(emptyList(), document.uris)
    }
}
