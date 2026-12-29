package nz.myinspection.app.export.backup

import java.io.IOException
import java.io.OutputStream
import kotlin.test.*

class AndroidDocumentsTest {
    private val calls = mutableListOf<String>()
    private val document = object : OutputStream() {
        override fun write(b: Int) { calls += "byte" }
        override fun write(bytes: ByteArray, from: Int, count: Int) { calls += "write $from $count" }
        override fun flush() { calls += "flush" }
        override fun close() { calls += "close" }
    }
    @BeforeTest fun setUp() = calls.clear()

    @Test fun `a document gets each block whole, and is synced once between its last byte and its close`() {
        SyncedStream(document) { calls += "sync" }.run { write(ByteArray(9), 2, 5); write(1); flush(); close(); close() }
        assertEquals(listOf("write 2 5", "byte", "flush", "sync", "close"), calls)
    }

    @Test fun `a failed sync is the failure of the close, and the document is closed`() {
        val failure = IOException("no space")
        assertSame(failure, assertFailsWith<IOException> { SyncedStream(document) { throw failure }.close() })
        assertEquals(listOf("close"), calls)
    }
}
