package nz.myinspection.app.feature.restore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import nz.myinspection.app.feature.backup.RunPassword
import nz.myinspection.app.feature.restore.RestoreRun.State

/** The document that the user chose on the page Restore, and the entry of its password. Keep it with `rememberSaveable` and [Saver], which saves the document and never the entry. */
class RestoreForm private constructor(saved: List<Any?>) {
    constructor() : this(listOf(null, null, false, null))

    private var uri by mutableStateOf(saved[0] as String?)
    var name by mutableStateOf(saved[1] as String?); private set
    /** The run got this document. Before that, the problem of the run is one of an earlier document. */
    private var isTried by mutableStateOf(saved[2] as Boolean)
    /** The document that the user chose last, until [named] brings its name. A new page reads the name again. */
    var waiting by mutableStateOf((saved[3] as String?)?.let(::Choice)); private set
    private var isPicking = false // in no saved form, because the answer of an open picker comes to the new page
    val entered = TextFieldState()
    var isRevealed by mutableStateOf(false)

    /** One document that the picker gave. It has no equals, so the same document again is a new choice and the page reads its name again. */
    class Choice(val uri: String)

    /** Opens the picker with [launch], and does nothing while one is open. A [launch] that throws opened none. */
    fun pick(launch: () -> Unit) { if (!isPicking) { launch(); isPicking = true } }
    /** The answer of the picker, null if the user chose nothing. A later document takes the place of one that waits. */
    fun answer(uri: String?) { isPicking = false; if (uri != null) waiting = Choice(uri) }
    /** The name of [choice] came. After a later choice it changes nothing. */
    fun named(choice: Choice, name: String?) { if (choice === waiting) choose(choice.uri, name) }
    /** The page has nothing to show: no document, no problem and no file that stays. A closed picker then closes the page. */
    fun isBlank(state: State): Boolean = state == State.Closed() && uri == null && waiting == null
    fun choose(uri: String, name: String?) { clear(); this.uri = uri; this.name = name; isTried = false; waiting = null }

    /** The problem that the page shows. A new document hides the one of an earlier document. */
    fun problem(closed: State.Closed): RestoreProblem? = closed.problem.takeIf { uri == null || isTried }

    /** What the page offers, the main step first. PASSWORD and AGAIN ask for the password of the chosen document. FILE is always there: the right to read the
     *  document can be gone, and the app cannot tell that from an offline provider. Choosing the same document again gives a new right. */
    fun steps(closed: State.Closed): List<RestoreStep> = listOf(if (uri == null) RestoreStep.FILE else problem(closed)?.next ?: RestoreStep.PASSWORD, RestoreStep.FILE).distinct()

    /** Gives the document and the entry to [start], as [RestoreRun.check] takes them, and empties the entry. Without one of the two, while a picker is open, or while a document waits for its name, it does nothing. */
    fun check(start: (String, String?, RunPassword) -> Boolean) {
        val document = uri ?: return
        val entry = entered.text
        if (entry.isEmpty() || isPicking || waiting != null) return
        clear()
        isTried = start(document, name, RunPassword(CharArray(entry.length) { entry[it] })) || isTried
    }

    /** Hides and empties the entry. An undo would bring the text back, so the history goes too. */
    @OptIn(ExperimentalFoundationApi::class)
    fun clear() { isRevealed = false; entered.clearText(); entered.undoState.clearHistory() }

    companion object {
        val Saver: Saver<RestoreForm, Any> = listSaver<RestoreForm, Any?>({ listOf(it.uri, it.name, it.isTried, it.waiting?.uri) }, { RestoreForm(it) })
    }
}
