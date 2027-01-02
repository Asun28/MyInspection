package nz.myinspection.app.feature.property

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** The question `Discard draft?` of one property and the undo after it. It holds no activity. [scope] outlives the page and runs on the main thread, where the page also calls this.
 * [undoTime] is the time of the undo, and of ENDED after it. [discard] gives null and [restore] gives FAILED when they fail; neither throws, and each calls core off the main thread. */
class DraftDiscarding(private val scope: CoroutineScope, private val undoTime: suspend () -> Unit = { delay(6_000) }, private val discard: suspend (String) -> DiscardOutcome?, private val restore: suspend (DiscardToken) -> RestoreResult) {
    /** The id of the draft that the open question names. Null while no question is open. */
    var asked by mutableStateOf<String?>(null)
        private set
    /** Why the last discard of the open question failed. */
    var problem by mutableStateOf<String?>(null)
        private set
    var offer by mutableStateOf<UndoOffer?>(null)
        private set
    /** True while core discards or restores. */
    var isBusy by mutableStateOf(false)
        private set
    /** The number of answers of core. The page reads its property again after each one. */
    var answers by mutableIntStateOf(0)
        private set
    private var token: DiscardToken? = null // null when no undo is left
    private var timer: Job? = null

    /** Opens the question for the draft [id], unless one is open or core works. The property has a draft again, so core restores no earlier one and its offer goes. */
    fun ask(id: String) { if (!isBusy && asked == null) { asked = id; token = null; show(null) } }

    /** Closes the question and keeps the draft. Does nothing during a discard. */
    fun keep() { if (!isBusy) { asked = null; problem = null } }

    /** Discards the draft of the question. A failure keeps the question open and names the cause. */
    fun discard() {
        val id = asked ?: return
        work {
            problem = null
            val outcome = discard(id)
            problem = outcome.problem
            if (outcome is DiscardOutcome.Discarded) { asked = null; token = outcome.token; show(UndoOffer.DISCARDED) }
        }
    }

    /** Restores the discarded draft, also as the second try. After the undo time it does nothing, and a restore that runs at that moment still counts. */
    fun undo() {
        val open = token ?: return
        work {
            val result = restore(open)
            if (result != RestoreResult.FAILED) token = null
            if (token != null) offer = UndoOffer.FAILED else show(UndoOffer.ENDED.takeIf { result != RestoreResult.RESTORED })
        }
    }

    /** Shows [next] for the undo time, or no offer when it is null. A restore that runs at the end of it gives the next message itself. */
    private fun show(next: UndoOffer?) {
        timer?.cancel()
        offer = next
        if (next != null) timer = scope.launch { undoTime(); token = null; if (!isBusy) show(UndoOffer.ENDED.takeIf { offer == UndoOffer.FAILED }) }
    }

    private fun work(step: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        scope.launch { step(); answers++; isBusy = false }
    }
}
