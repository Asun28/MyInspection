package nz.myinspection.app.feature.restore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.saveable.*
import kotlin.test.*
import nz.myinspection.app.feature.backup.RunPassword
import nz.myinspection.app.feature.restore.RestoreProblem.*
import nz.myinspection.app.feature.restore.RestoreRun.State
import nz.myinspection.app.feature.restore.RestoreStep.*

class RestoreFormTest {
    private lateinit var form: RestoreForm; private val starts = mutableListOf<List<String?>>(); private var accepts = true
    @BeforeTest fun setUp() { form = RestoreForm(); starts.clear(); accepts = true }
    private fun start(uri: String, name: String?, runPassword: RunPassword): Boolean { starts += listOf(uri, name, runPassword.use { it.characters.concatToString() }); return accepts }
    private fun enter(text: String) { form.entered.setTextAndPlaceCursorAtEnd(text); form.isRevealed = true }
    /** The form after a turn of the device, from what [RestoreForm.Saver] saves. */
    private fun saved(form: RestoreForm): List<Any?> = with(RestoreForm.Saver) { SaverScope { true }.save(form) } as List<Any?>
    private fun shown(form: RestoreForm, problem: RestoreProblem?) = State.Closed(problem).let { form.problem(it) to form.steps(it) }

    @Test fun `the page asks for a document, then for its password, and a problem belongs to the document that had it`() {
        assertEquals(listOf(null to listOf(FILE), PASSWORD_NOT_ACCEPTED to listOf(FILE)), listOf(null, PASSWORD_NOT_ACCEPTED).map { shown(form, it) }, "no document, for example on a new page after a check")
        val entry = listOf(PASSWORD, FILE); form.choose("content://x/1", "a.mibk"); assertEquals(null to entry, shown(form, DAMAGED), "a problem of an earlier document"); assertEquals("a.mibk", form.name)
        enter("maple"); form.check(::start)
        for (next in listOf(form, RestoreForm.Saver.restore(saved(form))!!))
            assertEquals(listOf(null to entry, PASSWORD_NOT_ACCEPTED to entry, SOURCE_UNAVAILABLE to listOf(AGAIN, FILE), DAMAGED to listOf(FILE)), listOf(null, PASSWORD_NOT_ACCEPTED, SOURCE_UNAVAILABLE, DAMAGED).map { shown(next, it) })
        form.choose("content://x/1", "a.mibk"); assertEquals(null to entry, shown(form, SOURCE_UNAVAILABLE), "the same document again, with a new right")
        enter("maple"); form.check(::start); assertEquals(SOURCE_UNAVAILABLE to listOf(AGAIN, FILE), shown(form, SOURCE_UNAVAILABLE)); assertEquals(listOf<String?>("content://x/1", "content://x/1"), starts.map { it[0] })
        accepts = false; enter(" "); form.check(::start); assertEquals(SOURCE_UNAVAILABLE to listOf(AGAIN, FILE), shown(form, SOURCE_UNAVAILABLE), "a refused start changes no problem"); assertEquals(" ", starts.last()[2], "an entry of one space")
        form.choose("content://x/2", null); assertEquals(null to entry, shown(form, DAMAGED)); assertNull(form.name)
        enter("maple"); form.check(::start); assertEquals(null to entry, shown(form, DAMAGED), "the run refused the document")
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test fun `a check gets the document and the entry once, and the entry is in no saved form`() {
        enter("maple"); form.check(::start); assertEquals("maple", "${form.entered.text}", "no document")
        form.choose("content://x/1", "a.mibk"); assertEquals("" to false, "${form.entered.text}" to form.isRevealed, "an entry for another document"); form.check(::start); assertEquals(emptyList(), starts, "no entry")
        enter(" ma ple "); assertEquals(listOf("content://x/1", "a.mibk", false, null), saved(form)); form.check(::start)
        assertEquals(listOf<List<String?>>(listOf("content://x/1", "a.mibk", " ma ple ")), starts); assertEquals(listOf<Any>("", false, false), listOf("${form.entered.text}", form.isRevealed, form.entered.undoState.canUndo))
        form.check(::start); assertEquals(1, starts.size); assertEquals(listOf("content://x/1", "a.mibk", true, null), saved(form))
    }

    @Test fun `one picker opens at a time, and a choice that waits for its name starts no check, is not lost and keeps the page open`() {
        var opened = 0; fun RestoreForm.tap() = pick { opened++ }
        fun next() = RestoreForm.Saver.restore(saved(form))!!
        fun held(entry: String, vararg saved: Any?, message: String) = assertEquals(Triple(entry, 0, saved.toList()), Triple("${form.entered.text}", starts.size, saved(form)), message)
        assertTrue(form.isBlank(State.Closed())); for (state in listOf(State.Closed(DAMAGED), State.Closed(filesStay = true))) assertFalse(form.isBlank(state), "$state")
        form.answer("content://x/0"); assertFalse(form.isBlank(State.Closed()), "only a document without its name")
        form.named(form.waiting!!, "a.mibk"); assertFalse(form.isBlank(State.Closed()), "a document"); enter("maple")

        form.tap(); form.tap(); assertEquals(1, opened, "a second tap before the answer"); next().tap(); assertEquals(2, opened, "a new page")
        form.check(::start); held("maple", "content://x/0", "a.mibk", false, null, message = "a picker is open")
        form.answer(null); assertFailsWith<IllegalStateException> { form.pick { error("no app") } }; form.tap(); assertEquals(3, opened, "no picker opened")
        held("maple", "content://x/0", "a.mibk", false, null, message = "no document came")

        form.answer("content://x/2"); form.tap(); assertEquals(4, opened, "the name is not read yet"); form.answer(null)
        form.check(::start); held("maple", "content://x/0", "a.mibk", false, "content://x/2", message = "a document waits for its name"); assertEquals("content://x/2", next().waiting?.uri)
        val late = form.waiting!!; form.answer(late.uri); assertNotSame(late, form.waiting); assertNotEquals(late, form.waiting, "the same document again is a new choice")
        form.answer("content://x/3"); form.named(late, "b.mibk"); held("maple", "content://x/0", "a.mibk", false, "content://x/3", message = "a late name of an earlier choice")
        form.named(form.waiting!!, null); held("", "content://x/3", null, false, null, message = "the entry was for the document before")
        enter("birch"); form.check(::start); assertEquals(listOf<List<String?>>(listOf("content://x/3", null, "birch")), starts)
    }
}
