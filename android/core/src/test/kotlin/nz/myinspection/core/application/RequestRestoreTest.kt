package nz.myinspection.core.application

import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.application.RestoreRequest.*
import nz.myinspection.core.media.PhotoOrphanCleanupDecision.*

/** Each wait ends the test with an error after 20 seconds. No order between the threads depends on that time. Each test waits for the end of its threads. */
class RequestRestoreTest {
    private lateinit var data: DataFixture
    private val order = CopyOnWriteArrayList<String>(); private val threads = CopyOnWriteArrayList<Thread>()
    @BeforeTest fun setUp() { data = DataFixture(); order.clear(); threads.clear() }
    @AfterTest fun tearDown() = try { threads.forEach { it.join(20_000); assertFalse(it.isAlive, "a thread is left") } } finally { data.close() }

    private val app get() = data.assembly
    private fun start(work: Runnable) = thread(isDaemon = true) { work.run() }.also { threads += it }
    private fun <T> onAnotherThread(work: () -> T) = FutureTask(work).also { start(it) }
    private fun <T> FutureTask<T>.end(): T = get(20, TimeUnit.SECONDS)
    private fun until(what: String, done: () -> Boolean) { val limit = System.nanoTime() + 20_000_000_000; while (!done()) check(System.nanoTime() < limit) { "not in time: $what" } }
    private fun cleanup(delete: () -> Unit = {}, leftovers: () -> Unit = {}) = app.photoCleanup().run(data.files.mediaRoot, { delete(); true }, {}, leftovers).decision
    /** Starts a restore on another thread and returns when it waits for the photo files, or for a write. */
    private fun restoreThatWaits(): FutureTask<RestoreRequest?> { val restore = FutureTask { app.requestRestore(20_000) { order += "request"; STANDS } }; val waiting = start(restore); until("the restore waits") { waiting.state == Thread.State.TIMED_WAITING || restore.isDone }; return restore }
    /** What a write, a photo and a cleanup of another thread get. */
    private fun writes() = onAnotherThread { listOf(app.gatedWrite { "written" }, app.photoRun().storing { "stored" }, cleanup()) }.end()
    private val open = listOf(GatedWrite.Done("written"), "stored", SUCCESS); private val closed = listOf(GatedWrite.Closed, null, RETRY)

    @Test(timeOut = 60_000) fun `a restore waits for a write that runs, and until then its own steps and other writes go on`() {
        val restore = FutureTask { app.requestRestore(20_000) { order += "request"; STANDS } }
        val write = app.gatedWrite {
            val waiting = start(restore); until("the restore waits") { waiting.state == Thread.State.TIMED_WAITING || restore.isDone }
            order += onAnotherThread { app.gatedWrite { "another write" }.toString() }.end()
            app.gatedWrite { order += "own step" }; "written"
        }
        assertEquals(GatedWrite.Done("written") to STANDS, write to restore.end())
        assertEquals(listOf("Done(value=another write)", "own step", "request"), order.toList())
    }

    @Test(timeOut = 60_000) fun `a restore waits for the file and the record of a photo, and until then other writes go on`() {
        val restore = FutureTask { app.requestRestore(20_000) { order += "request"; STANDS } }
        val photo = app.photoRun().storing {
            val waiting = start(restore); until("the restore waits") { waiting.state == Thread.State.TIMED_WAITING || restore.isDone }
            order += onAnotherThread { app.gatedWrite { "another write" }.toString() }.end(); order += "file"
            app.gatedWrite { order += "record" }; "stored"
        }
        assertEquals("stored" to STANDS, photo to restore.end())
        assertEquals(listOf("Done(value=another write)", "file", "record", "request"), order.toList())
    }

    @Test(timeOut = 60_000) fun `a restore waits for the photo cleanup that runs, and no step of that cleanup waits for the restore`() {
        data.execute("UPDATE photo SET deleted_at = 1 WHERE rel_path = '${data.photo(1, "removed jpeg")}'")
        lateinit var restore: FutureTask<RestoreRequest?>
        val decision = cleanup(delete = {
            restore = onAnotherThread { app.requestRestore(20_000) { order += "request"; STANDS } }
            until("the restore waits for the files") { app.photoFiles.hasQueuedThreads() || restore.isDone }
            order += app.gatedWrite { "a step in the database" }.toString(); order += "delete"
        })
        assertEquals(SUCCESS to STANDS, decision to restore.end())
        assertEquals(listOf(GatedWrite.Closed.toString(), "delete", "request"), order.toList())
    }

    @Test(timeOut = 60_000) fun `a restore waits for the delete of the leftovers, and after its request nothing deletes them`() {
        var restore: FutureTask<RestoreRequest?>? = null
        assertEquals(SUCCESS, cleanup(leftovers = { restore = restoreThatWaits(); order += "leftovers" })); assertEquals(STANDS, restore?.end())
        assertEquals(RETRY, cleanup(leftovers = { order += "too late" })); assertEquals(listOf("leftovers", "request"), order.toList())
    }

    @Test(timeOut = 60_000) fun `a photo save, the cleanup and a restore do not wait for each other in a circle`() {
        val onePhoto = Any() // stands for the lock that a save of the app takes before the gate
        val (record, clean, restore) = synchronized(onePhoto) { app.photoRun().storing {
            val clean = onAnotherThread { cleanup(leftovers = { synchronized(onePhoto) { order += "leftovers" } }) }
            until("the cleanup has the files") { app.photoFiles.availablePermits() == 0 || clean.isDone }; val restore = restoreThatWaits()
            Triple(app.gatedWrite { "record" }, clean, restore)
        }!! }
        assertEquals(listOf(GatedWrite.Done("record"), SUCCESS, STANDS), listOf(record, clean.end(), restore.end())); assertEquals(listOf("leftovers", "request"), order.toList())
    }

    @Test(timeOut = 60_000) fun `during a request nothing writes, and only after a request that does not stand the app writes on`() {
        for (answer in listOf(LOW_STORAGE, NOT_ASKED, NOT_ASKED)) {
            assertEquals(answer, app.requestRestore(0) { assertEquals(closed, writes(), "during the request"); answer })
            assertEquals(open, writes(), "after $answer")
        }
        for (end in listOf({ STANDS }, { EARLIER_RESTORE }, { throw OutOfMemoryError("nobody knows") })) DataFixture().let { other ->
            data.close(); data = other
            val answer = runCatching { app.requestRestore(0, end) }.toString()
            assertEquals(closed, writes(), "after $answer")
        }
    }

    @Test(timeOut = 60_000) fun `while something writes for too long nothing is asked, and the app writes on`() {
        fun ask() = onAnotherThread { app.requestRestore(50) { STANDS.also { order += "request" } } }.end()
        app.gatedWrite { assertNull(ask(), "a write runs") }
        app.keepingPhotoFiles { assertNull(ask(), "the photo files are in use"); assertEquals(GatedWrite.Done("written"), app.gatedWrite { "written" }) }
        val begin = System.nanoTime(); fun ms() = (System.nanoTime() - begin) / 1_000_000
        app.keepingPhotoFiles { // The two waits share one limit: 3 of its 4 seconds go to the write. A new limit for the photo files would end after 7 seconds.
            lateinit var both: FutureTask<Pair<RestoreRequest?, Long>>
            app.gatedWrite { both = onAnotherThread { app.requestRestore(4_000) { STANDS.also { order += "request" } } to ms() }; until("3 seconds") { ms() >= 3_000 } }
            val (answer, end) = both.end(); assertNull(answer, "first a write, then the photo files"); assertTrue(end < 6_000, "the end came after $end ms")
        }
        assertEquals(emptyList<String>() to open, order.toList() to writes())
        assertEquals(STANDS, ask())
    }
}
