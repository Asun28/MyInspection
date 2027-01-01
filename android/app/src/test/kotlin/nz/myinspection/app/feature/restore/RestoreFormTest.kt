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
        enter(" ma ple "); assertEquals(listOf("content://x/1", "a.mibk", false), saved(form)); form.check(::start)
        assertEquals(listOf<List<String?>>(listOf("content://x/1", "a.mibk", " ma ple ")), starts); assertEquals(listOf<Any>("", false, false), listOf("${form.entered.text}", form.isRevealed, form.entered.undoState.canUndo))
        form.check(::start); assertEquals(1, starts.size); assertEquals(listOf("content://x/1", "a.mibk", true), saved(form))
    }
}
