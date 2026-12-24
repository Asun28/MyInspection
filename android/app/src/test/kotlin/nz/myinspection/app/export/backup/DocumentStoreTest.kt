package nz.myinspection.app.export.backup

import java.io.*
import kotlin.test.*
import nz.myinspection.core.media.archive.ArchiveIdentity

/** A document in memory. [on] runs before each call with its name and the number of the open: 1 looks for content, 2 writes and 3 reads back.
 *  [gone] is the number of an open that gives no stream. */
internal class MemoryDocument(var bytes: ByteArray = ByteArray(0), private val gone: Int = 0, private val on: (String) -> Unit = {}) : DocumentAccess {
    private var n = 0
    val uris = mutableListOf<String>()
    private fun <T> open(uri: String, stream: () -> T): T? { uris += uri; on("open ${++n}"); return if (n == gone) null else stream() }
    override fun openForWrite(uri: String): OutputStream? = open(uri) { object : ByteArrayOutputStream() {
        init { bytes = ByteArray(0) }
        override fun write(b: ByteArray, off: Int, len: Int) { on("write $n"); super.write(b, off, len) }
        override fun flush() = on("flush $n")
        override fun close() { on("close $n"); bytes = toByteArray() }
    } }
    override fun openForRead(uri: String): InputStream? = open(uri) { object : ByteArrayInputStream(bytes) {
        override fun read(): Int { on("read $n"); return super.read() }
        override fun read(b: ByteArray, off: Int, len: Int): Int { on("read $n"); return super.read(b, off, len) }
        override fun close() = on("close $n")
    } }
}

class DocumentStoreTest {
    private val target = ArchiveIdentity("SAF_DOCUMENT", "x", "content://x/1", null)
    private val full = { throw IOException("content://x/1", IOException("write failed: ENOSPC (No space left on device)")) }
    private fun DocumentStore.copy() { write(target) { it.write("data".toByteArray()); it.write(33); it.flush() }; assertEquals("data!", reopen(target).input.use { it.readBytes() }.decodeToString()) }

    @Test fun `an archive goes into an empty document and is read back from it`() {
        val calls = mutableListOf<String>(); val document = MemoryDocument { calls += it }; val store = DocumentStore(document).apply { copy() }
        assertEquals("open 1, read 1, close 1, open 2, write 2, flush 2, close 2, open 3, read 3, close 3", calls.distinct().joinToString())
        assertEquals(listOf(null, true, List(3) { "content://x/1" }), listOf(store.failure, store.attempted, document.uris))
    }

    @Test fun `a document with content is not changed, also if its close fails`() {
        for (closeFails in listOf(false, true)) {
            val older = MemoryDocument("\u0000older backup".toByteArray()) { if (closeFails && it == "close 1") full() }; val store = DocumentStore(older)
            assertFailsWith<IOException> { store.copy() }
            assertEquals(listOf(DocumentFailure.NOT_EMPTY, false, "\u0000older backup"), listOf(store.failure, store.attempted, older.bytes.decodeToString()))
        }
    }

    @Test fun `the first failure of each call has its reason and shows no file name`() {
        for (call in listOf("open 1", "read 1", "close 1", "open 2", "write 2", "flush 2", "close 2", "open 3", "read 3", "close 3")) for (closeFails in listOf(false, true)) {
            var failed = false
            val store = DocumentStore(MemoryDocument { if (it == call) { failed = true; full() }; if (failed && closeFails) throw SecurityException("content://x/1") })
            val thrown = assertFailsWith<IOException>(call) { store.copy() }
            assertEquals(Triple(DocumentFailure.FULL, !call.endsWith("1"), false), Triple(store.failure, store.attempted, "content://" in thrown.stackTraceToString()), "$call, close fails: $closeFails")
        }
        for (gone in 1..3) {
            val store = DocumentStore(MemoryDocument(gone = gone)); assertFailsWith<IOException> { store.copy() }
            assertEquals(DocumentFailure.UNAVAILABLE to (gone > 1), store.failure to store.attempted, "no stream at open $gone")
        }
    }

    @Test fun `an archive that fails first gives no reason of the provider`() {
        for (first in listOf(FileNotFoundException("a photo"), OutOfMemoryError())) for (closeFails in listOf(false, true)) {
            val document = MemoryDocument { if (closeFails && it == "close 2") full() }; val store = DocumentStore(document)
            assertSame(first, assertFails { store.write(target) { it.write(1); throw first } })
            assertEquals(Triple(null, true, if (closeFails) 0 else 1), Triple(store.failure, store.attempted, document.bytes.size), "the document is closed")
        }
        val short = MemoryDocument(); val store = DocumentStore(short)
        store.write(target) { it.write("data".toByteArray()) }; short.bytes = short.bytes.copyOf(2)
        assertEquals("da" to null, store.reopen(target).input.use { it.readBytes() }.decodeToString() to store.failure, "the receipt service refuses these bytes")
    }
}
