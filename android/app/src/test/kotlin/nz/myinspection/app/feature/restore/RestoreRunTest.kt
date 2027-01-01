package nz.myinspection.app.feature.restore

import java.io.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.app.export.backup.DocumentAccess
import nz.myinspection.app.feature.backup.*
import nz.myinspection.app.feature.restore.RestoreProblem.*
import nz.myinspection.app.feature.restore.RestoreRun.State
import nz.myinspection.core.application.*
import nz.myinspection.core.application.RestoreRequest.*

class RestoreRunTest {
    private val good = CheckedBackup.Ready(5, RestoreNumbers(2, 3, 4), RestoreNumbers(1, 1, 1))
    private val ready = State.Ready(good, "a.mibk")
    private val calls = mutableListOf<String>(); private val zeros = "\u0000".repeat(4)
    private var working = false // true on the thread of the run, which is not the main thread
    private lateinit var checks: (InputStream, CharArray) -> CheckedBackup
    private lateinit var clears: () -> Boolean
    private lateinit var open: (String) -> InputStream?
    private lateinit var asks: () -> RestoreRequest?; private lateinit var work: (() -> Unit) -> Unit
    private lateinit var run: RestoreRun; private lateinit var oneRun: OneRun
    private class ProcessEnd : Error()
    @BeforeTest fun setUp() {
        calls.clear(); checks = { _, _ -> good }; clears = { true }; open = { "data".byteInputStream() }; asks = { STANDS }; work = { it() }
        run = RestoreRun(access, files, OneRun({ working = true; it(); working = false }, { it() }).also { oneRun = it }, { work(it) }) { calls += "end of the process"; throw ProcessEnd() }
    }

    private val files = object : RestoreFiles {
        override fun check(archive: InputStream, passphrase: CharArray) = checks(archive, passphrase)
        override fun request(checked: CheckedBackup.Ready): RestoreRequest? { assertSame(good, checked); calls += "request"; return asks() }
        override fun clear(): Boolean { calls += "clear"; return clears() }
    }
    private val access = object : DocumentAccess {
        override fun openForWrite(uri: String) = fail("a restore writes no document")
        override fun openForRead(uri: String): InputStream? = open(uri)
    }
    private fun check(runPassword: RunPassword = RunPassword("pass".toCharArray())) = run.check("content://x/1", "a.mibk", runPassword)

    @Test fun `a good backup waits for the user, and another one is refused with its password closed`() {
        fun refused() {
            val state = run.state; val other = RunPassword("word".toCharArray()); val held = other.characters
            assertFalse(check(other)); assertEquals(zeros, held.concatToString()); assertSame(state, run.state)
        }
        val mine = RunPassword("pass".toCharArray()); val held = mine.characters
        open = { uri ->
            calls += "open $uri $working"
            object : ByteArrayInputStream("data".toByteArray()) { override fun close() { calls += "close $working"; throw IOException("the provider is gone") } }
        }
        checks = { archive, passphrase ->
            assertSame(held, passphrase); assertEquals(State.Checking, run.state); refused()
            assertFalse(check(mine)); assertEquals("pass", held.concatToString()); assertEquals("data", archive.reader().readText()); good
        }
        assertTrue(check(mine)); assertEquals<State>(State.Ready(good, "a.mibk"), run.state); assertSame(good, (run.state as State.Ready).backup)
        assertEquals(listOf("open content://x/1 true", "close true"), calls); assertEquals(zeros, held.concatToString()); refused()
    }

    @Test fun `each backup that is not good has its reason, and says if files stay`() {
        fun ends(problem: RestoreProblem, stays: Boolean = false) { assertTrue(check()); assertEquals<State>(State.Closed(problem, stays), run.state) }
        checks = { _, _ -> CheckedBackup.Refused(RestoreRefusal.DAMAGED, true) }; ends(DAMAGED, true)
        checks = { _, _ -> CheckedBackup.Unusable(DatabaseCheck.NotChecked, true) }; ends(NOT_CHECKED, true)
        for (none in listOf<(String) -> InputStream?>({ null }, { throw FileNotFoundException() }, { throw SecurityException() })) { open = none; ends(SOURCE_UNAVAILABLE, true) } // no cleanup ran
        open = { "".byteInputStream() }; checks = { archive, _ -> assertEquals(-1, archive.read()); CheckedBackup.Refused(RestoreRefusal.NOT_SUPPORTED, false) }; ends(NOT_SUPPORTED)
        open = { null }; ends(SOURCE_UNAVAILABLE); assertEquals(emptyList(), calls)
        open = { "data".byteInputStream() }; checks = { _, _ -> throw OutOfMemoryError() }; ends(UNEXPECTED); assertEquals(listOf("clear"), calls)
        clears = { false }; ends(UNEXPECTED, true); clears = { throw OutOfMemoryError() }; ends(UNEXPECTED, true)
        clears = { true }; open = { throw OutOfMemoryError() }; ends(UNEXPECTED) // an Error of the provider
    }

    @Test fun `a request that can stand ends the process, and the page never says that the data is unchanged`() {
        for (end in listOf({ STANDS }, { EARLIER_RESTORE }, { throw OutOfMemoryError() }, { error("nobody knows") })) {
            setUp(); run.commit(); assertEquals(emptyList(), calls, "nothing is ready"); check()
            asks = { run.cancel(); val checked = check(); run.commit(); calls += "$checked ${run.state}"; end() }
            work = { calls += "work"; it() }; assertFailsWith<ProcessEnd> { run.commit() }
            assertEquals<Any>(State.Committing to listOf("work", "request", "false Committing", "end of the process"), run.state to calls)
        }
    }

    @Test fun `after a request that does not stand the backup stays ready with the reason, and the user can ask again`() {
        check()
        for ((answer, problem) in listOf(null to STILL_WRITING, RestoreRequest.LOW_STORAGE to RestoreProblem.LOW_STORAGE, RestoreRequest.NOT_ASKED to RestoreProblem.NOT_ASKED)) {
            asks = { answer }; run.commit(); assertEquals<State>(ready.copy(problem = problem), run.state)
        }
        assertEquals(List(3) { "request" }, calls)
    }

    @Test(timeOut = 60_000) fun `a cancel that meets the end of a check deletes the backup, whichever comes first`() {
        lateinit var cancel: Thread
        checks = { _, _ -> cancel = thread(isDaemon = true) { run.cancel() }; while (cancel.isAlive && cancel.state != Thread.State.BLOCKED) Thread.sleep(1); good }
        synchronized(run) { check(); assertEquals<State>(ready, run.state, "the check ended while the cancel waited for its turn") }
        cancel.join(); assertEquals<Any>(State.Closed() to listOf("clear"), run.state to calls)
        calls.clear(); checks = { _, _ -> run.cancel(); good }; check(); assertEquals<Any>(State.Closed() to listOf("clear"), run.state to calls, "the cancel came first")
    }

    @Test(timeOut = 120_000) fun `a cancel ends a check also while the provider does not answer, and its late answer changes nothing`() {
        for (hangs in listOf("open", "read", "close")) {
            setUp(); val reached = CountDownLatch(1); val answer = CountDownLatch(1); val closed = CountDownLatch(1)
            fun call(name: String) { if (name == hangs) { reached.countDown(); answer.await(60, TimeUnit.SECONDS) } }
            open = { call("open"); object : ByteArrayInputStream("data".toByteArray()) { override fun read(into: ByteArray, from: Int, count: Int): Int { call("read"); return super.read(into, from, count) }; override fun close() { call("close"); closed.countDown() } } }
            checks = { archive, _ -> try { archive.readBytes(); good } catch (_: IOException) { CheckedBackup.Refused(RestoreRefusal.SOURCE_UNAVAILABLE, false) } }
            val first = thread(isDaemon = true) { check() }; assertTrue(reached.await(30, TimeUnit.SECONDS)); run.cancel(); first.join(30_000)
            assertEquals<Any>(State.Closed() to listOf("clear"), run.state to calls, hangs)
            open = { "data".byteInputStream() }; check(); assertEquals<State>(ready, run.state); answer.countDown(); assertTrue(closed.await(30, TimeUnit.SECONDS)); assertEquals<Any>(ready to listOf("clear"), run.state to calls)
        }
    }

    @Test fun `a cancel stops a check at its next read, deletes the data and leaves no problem`() {
        run.cancel(); assertEquals<State>(State.Closed(), run.state, "nothing is open")
        checks = { archive, _ ->
            archive.read(); run.cancel(); assertEquals(State.Cancelling, run.state); assertFailsWith<IOException> { archive.read() }; assertFailsWith<IOException> { archive.read(ByteArray(2)) }
            CheckedBackup.Refused(RestoreRefusal.SOURCE_UNAVAILABLE, false)
        }
        clears = { !check() && run.state == State.Cancelling } // no second check can start before the end of the first one
        check(); assertEquals<Any>(State.Closed() to listOf("clear"), run.state to calls)
        checks = { _, _ -> run.cancel(); good }; clears = { false }; check(); assertEquals<State>(State.Closed(filesStay = true), run.state, "after the last read")
        var beside: Any? = null; oneRun.start(RunPassword("pass".toCharArray()), {}, { beside = check() to run.state }, {}); assertEquals<Any?>(false to State.Closed(filesStay = true), beside, "the last check has not quite ended")
        checks = { _, _ -> good }; check(); lateinit var later: () -> Unit; work = { later = it }
        run.cancel(); assertEquals(State.Cancelling, run.state); run.commit(); assertFalse(check()); later(); assertEquals<Any>(State.Closed(filesStay = true) to 3, run.state to calls.size)
    }

    companion object {
        /** The run of a composition that restores nothing. */
        fun unused(): RestoreRun {
            fun never(): Nothing = fail("a restore ran")
            val files = object : RestoreFiles { override fun check(archive: InputStream, passphrase: CharArray) = never(); override fun request(checked: CheckedBackup.Ready) = never(); override fun clear() = never() }
            val access = object : DocumentAccess { override fun openForWrite(uri: String) = never(); override fun openForRead(uri: String) = never() }
            return RestoreRun(access, files, OneRun({ never() }, { never() }), { never() }) { never() }
        }
    }
}
