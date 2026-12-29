package nz.myinspection.app.feature.restore

import java.io.*
import kotlin.test.*
import nz.myinspection.app.export.backup.DocumentAccess
import nz.myinspection.app.feature.backup.*
import nz.myinspection.app.feature.restore.RestoreProblem.*
import nz.myinspection.app.feature.restore.RestoreRun.State
import nz.myinspection.core.application.*

class RestoreRunTest {
    private val good = CheckedBackup.Ready(5, RestoreNumbers(2, 3, 4), RestoreNumbers(1, 1, 1))
    private val calls = mutableListOf<String>(); private val zeros = "\u0000".repeat(4)
    private var working = false // true on the thread of the run, which is not the main thread
    private lateinit var checks: (InputStream, CharArray) -> CheckedBackup
    private lateinit var clears: () -> Boolean
    private lateinit var open: (String) -> InputStream?
    private lateinit var run: RestoreRun
    @BeforeTest fun setUp() {
        calls.clear(); checks = { _, _ -> good }; clears = { true }; open = { "data".byteInputStream() }
        run = RestoreRun(access, files, OneRun({ working = true; it(); working = false }, { it() }))
    }

    private val files = object : RestoreFiles {
        override fun check(archive: InputStream, passphrase: CharArray) = checks(archive, passphrase)
        override fun request(checked: CheckedBackup.Ready) = fail("a request")
        override fun clear(): Boolean { calls += "clear"; return clears() }
    }
    private val access = object : DocumentAccess {
        override fun openForWrite(uri: String) = fail("a restore writes no document")
        override fun openForRead(uri: String): InputStream? = open(uri)
    }
    private fun check(password: RunPassword = RunPassword("pass".toCharArray())) = run.check("content://x/1", "a.mibk", password)

    @Test fun `a good backup waits for the user, and another one is refused with its password closed`() {
        fun refused() {
            val state = run.state; val other = RunPassword("word".toCharArray()); val held = other.characters
            assertFalse(check(other)); assertEquals(zeros, held.concatToString()); assertSame(state, run.state)
        }
        val password = RunPassword("pass".toCharArray()); val held = password.characters
        open = { uri ->
            calls += "open $uri $working"
            object : ByteArrayInputStream("data".toByteArray()) { override fun close() { calls += "close $working"; throw IOException("the provider is gone") } }
        }
        checks = { archive, passphrase ->
            assertSame(held, passphrase); assertEquals(State.Checking, run.state); refused()
            assertFalse(check(password)); assertEquals("pass", held.concatToString()); assertEquals("data", archive.reader().readText()); good
        }
        assertTrue(check(password)); assertEquals<State>(State.Ready(good, "a.mibk"), run.state); assertSame(good, (run.state as State.Ready).backup)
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
    }
}
