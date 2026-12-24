package nz.myinspection.app.export.backup

import java.io.IOException
import kotlin.test.*
import nz.myinspection.core.media.archive.ArchiveIdentity

class ReportingDocumentTest {
    private val target = ArchiveIdentity("SAF_DOCUMENT", "x", "content://x/1", null)

    /** One backup document. [events] gets each report and each call on [provider], in their order. The call [failAt] throws [thrown]. */
    private class Run(bytes: ByteArray = ByteArray(0), gone: Int = 0, failAt: String = "") {
        val events = mutableListOf<String>()
        val thrown = IOException(failAt)
        val provider = MemoryDocument(bytes, gone) { events += it; if (it == failAt) throw thrown }
        val document = ReportingDocument(provider) { phase, bytes -> events += "$phase $bytes" }
        val store = DocumentStore(document)
    }

    @Test fun `each phase is reported before its call, with the bytes that the provider took`(): Unit = Run().run {
        store.write(target) { it.write("data".toByteArray(), 1, 3); it.write(33); it.flush() }
        assertEquals("ata!", store.reopen(target).input.use { it.readBytes() }.decodeToString())
        assertEquals("open 1, read 1, close 1, ENCRYPTING 0, open 2, write 2, WRITING 3, write 2, WRITING 4, flush 2, close 2, VERIFYING 4, open 3, read 3, close 3",
            events.filterIndexed { n, event -> !event.startsWith("read") || events[n - 1] != event }.joinToString(), "only a repeated read counts once")
        assertEquals(List(3) { "content://x/1" }, provider.uris)
    }

    @Test fun `a document with content has no phase, and a failed call is not counted and keeps its reason`(): Unit {
        for ((run, reports, failure) in listOf(
            Triple(Run("older".toByteArray()), "", DocumentFailure.NOT_EMPTY),
            Triple(Run(gone = 2), "ENCRYPTING 0", DocumentFailure.UNAVAILABLE),
            Triple(Run(failAt = "write 2"), "ENCRYPTING 0", DocumentFailure.UNAVAILABLE),
            Triple(Run(failAt = "flush 2"), "ENCRYPTING 0, WRITING 1", DocumentFailure.UNAVAILABLE),
            Triple(Run(failAt = "close 2"), "ENCRYPTING 0, WRITING 1", DocumentFailure.UNAVAILABLE),
        )) {
            assertFailsWith<IOException> { run.store.write(target) { it.write(1); it.flush() } }
            assertEquals(reports to failure, run.events.filter { it[0].isUpperCase() }.joinToString() to run.store.failure)
        }
        Run(gone = 3).store.run { write(target) { it.write(1) }; assertFailsWith<IOException> { reopen(target) } }
        Run().run { document.openForWrite("content://x/1")!!.write(33); assertEquals("WRITING 1", events.last(), "a single byte, which DocumentStore never writes") }
        for (call in listOf("open 1", "write 1", "flush 1", "close 1")) Run(failAt = call).run {
            assertSame(thrown, assertFailsWith<IOException> { document.openForWrite("content://x/1")!!.run { write(1); flush(); close() } })
        }
    }
}
