package nz.myinspection.app.feature.restore

import java.io.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.test.*

class CancellableDocumentTest {
    @Volatile private var cancelled = false
    @Volatile private var onLook = {} // runs after each look of the reader at the cancel
    private val threads = ConcurrentHashMap.newKeySet<Thread>() // the threads that called a document
    @BeforeTest fun setUp() { cancelled = false; threads.clear() }
    @AfterTest fun `every thread ends`() { for (used in threads) { used.join(60_000); assertFalse(used.isAlive, "$used") } }

    /** Gives [bytes] in reads of at most [most]. [before] runs in each call, which it can hold or end. */
    private fun document(bytes: ByteArray, most: Int = Int.MAX_VALUE, before: (String) -> Unit = {}) = object : InputStream() {
        private val all = bytes.inputStream()
        override fun read(): Int = fail("one byte at a time")
        override fun read(into: ByteArray, from: Int, count: Int): Int { called("read"); return all.read(into, from, minOf(count, most)) }
        override fun close() { called("close") }
        fun called(name: String) { threads += Thread.currentThread(); before(name) }
    }
    private fun open(open: () -> InputStream?) = CancellableDocument.open({ cancelled.also { onLook() } }) { threads += Thread.currentThread(); open() }

    @Test(timeOut = 120_000) fun `a document gives its bytes in order without a wait for more, its end and its exceptions`() {
        val large = ByteArray(200_000) { (it % 251).toByte() } // no block of a buffer is like another one
        assertContentEquals(large, open { document(large) }!!.use { it.readBytes() })
        open { document(large.copyOf(3_000), most = 3) }!!.use { archive ->
            val into = ByteArray(5) { 9 }; assertEquals(3, archive.read(into, 1, 4)); assertContentEquals(byteArrayOf(9, 0, 1, 2, 9), into)
            assertEquals(3, archive.read()); assertEquals(listOf(1, 1, 3), listOf(1, 4, 4).map { archive.read(into, 0, it) }, "the rest of a read of the document, and then its next one") // the document itself gives 1, 3, 3
            assertContentEquals(byteArrayOf(6, 7, 8), into.copyOf(3)); assertContentEquals(large.copyOfRange(9, 3_000), archive.readBytes())
        }
        val answers = ArrayDeque(listOf(0, 1, 0, 0, -1))
        val slow = object : InputStream() { override fun read() = fail("one byte at a time"); override fun read(into: ByteArray, from: Int, count: Int) = answers.removeFirst().also { if (it == 1) into[from] = 7 } }
        open { slow }!!.use { assertEquals(listOf(7, -1), listOf(it.read(), it.read(ByteArray(2))), "a read of no byte is neither a byte nor the end") }
        open { document(ByteArray(0)) }!!.use { assertEquals(listOf(-1, 0, -1), listOf(it.read(), it.read(ByteArray(0)), it.read(ByteArray(2)))) }
        open { document(byteArrayOf(-2)) }!!.use { assertEquals(254, it.read()) }; assertNull(open { null })
        for (failure in listOf(SecurityException(), FileNotFoundException(), OutOfMemoryError())) {
            assertSame(failure, assertFails { open { throw failure } })
            for ((call, good) in listOf("read" to 0, "read" to 1, "close" to 0)) {
                var left = good; val broken = document(large, most = 3) { if (it == call && left-- == 0) throw failure }
                assertSame(failure, assertFails { open { broken }!!.use { it.read(ByteArray(3)); if (call == "read") it.readBytes() } }, "$call after $good")
            }
        }
        assertFalse(Thread.currentThread() in threads)
    }

    @Test(timeOut = 240_000) fun `after a cancel nobody waits for a call that hangs, and its late answer only closes the document`() {
        for (hangs in listOf("open", "read", "close")) for (late in listOf("after the reader", "at once", "a failure at once")) {
            cancelled = false; onLook = {}; val calls = mutableListOf<String>(); val reached = CountDownLatch(1); val answer = CountDownLatch(1); val into = ByteArray(4)
            val slow = document("data".toByteArray()) { calls += it; if (it == hangs) {
                val provider = Thread.currentThread(); reached.countDown() // "at once": the cancel and then the end of the call come directly after a look
                if (late != "after the reader") onLook = { onLook = {}; cancelled = true; answer.countDown(); for (ms in 1..30_000) if (provider.isAlive && provider.state != Thread.State.WAITING) Thread.sleep(1) }
                answer.await(60, TimeUnit.SECONDS); if (late == "a failure at once") throw SecurityException() } }
            val check = FutureTask { open { slow.called("open"); slow }?.use { calls += "given"; it.read(into) } }; thread(isDaemon = true, block = check::run)
            if (late == "after the reader") {
                assertTrue(reached.await(30, TimeUnit.SECONDS)); val looks = CountDownLatch(3); onLook = { looks.countDown() }
                assertTrue(looks.await(30, TimeUnit.SECONDS), "$hangs: the reader looks at the cancel again and again"); assertFalse(check.isDone); cancelled = true }
            assertIs<IOException>(assertFailsWith<ExecutionException>("$hangs, $late") { check.get(30, TimeUnit.SECONDS) }.cause)
            answer.countDown(); threads.forEach { it.join(30_000) }; assertEquals(if (hangs != "open") listOf("open", "given", "read", "close") else listOfNotNull("open", "close".takeIf { late != "a failure at once" }), calls, "$hangs, $late")
            assertContentEquals(if (hangs == "close") "data".toByteArray() else ByteArray(4), into, "$hangs, $late: the answer goes to nobody")
        }
        assertEquals(9, threads.size, "one thread for each document"); cancelled = false; val rest = open { document("data".toByteArray()) }!!; assertEquals('d'.code, rest.read()); cancelled = true
        assertFailsWith<IOException>("the bytes that are there") { rest.read() }; repeat(2) { rest.close() }
    }
}
