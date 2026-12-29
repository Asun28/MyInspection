package nz.myinspection.app.feature.restore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import nz.myinspection.app.feature.backup.RunPassword
import nz.myinspection.app.feature.restore.RestoreRun.State

/** The document that the user chose on the page Restore, and the entry of its password. Keep it with `rememberSaveable` and [Saver], which saves the document and never the entry. */
class RestoreForm private constructor(saved: List<Any?>) {
    constructor() : this(listOf(null, null, false))

    private var uri by mutableStateOf(saved[0] as String?)
    var name by mutableStateOf(saved[1] as String?); private set
    /** The run got this document. Before that, the problem of the run is one of an earlier document. */
    private var isTried by mutableStateOf(saved[2] as Boolean)
    val entered = TextFieldState()
    var isRevealed by mutableStateOf(false)

    fun choose(uri: String, name: String?) { clear(); this.uri = uri; this.name = name; isTried = false }

    /** The problem that the page shows. A new document hides the one of an earlier document. */
    fun problem(closed: State.Closed): RestoreProblem? = closed.problem.takeIf { uri == null || isTried }

    /** What the page offers, the main step first. PASSWORD and AGAIN ask for the password of the chosen document. FILE is always there: the right to read the
     *  document can be gone, and the app cannot tell that from an offline provider. Choosing the same document again gives a new right. */
    fun steps(closed: State.Closed): List<RestoreStep> = listOf(if (uri == null) RestoreStep.FILE else problem(closed)?.next ?: RestoreStep.PASSWORD, RestoreStep.FILE).distinct()

    /** Gives the document and the entry to [start], as [RestoreRun.check] takes them, and empties the entry. Without one of the two it does nothing. */
    fun check(start: (String, String?, RunPassword) -> Boolean) {
        val document = uri ?: return
        val entry = entered.text
        if (entry.isEmpty()) return
        clear()
        isTried = start(document, name, RunPassword(CharArray(entry.length) { entry[it] })) || isTried
    }

    /** Hides and empties the entry. An undo would bring the text back, so the history goes too. */
    @OptIn(ExperimentalFoundationApi::class)
    fun clear() { isRevealed = false; entered.clearText(); entered.undoState.clearHistory() }

    companion object {
        val Saver: Saver<RestoreForm, Any> = listSaver<RestoreForm, Any?>({ listOf(it.uri, it.name, it.isTried) }, { RestoreForm(it) })
    }
}
