package nz.myinspection.app.feature.report

import androidx.compose.runtime.*
import kotlinx.coroutines.*

/** The ways of one report out of this app, on one page. Nothing leaves before the user agreed, and one hand-off runs at a time. Use it on the main thread. */
class HandOffState {
    /** The user read that a copy leaves the app, and agreed. Set it to true only for the report that the page shows, after the user agreed for that report. Only [reset] stops a hand-off that runs. */
    var isAgreed by mutableStateOf(false)
    private var running by mutableStateOf<Job?>(null)
    val isBusy get() = running != null
    /** What the last hand-off tells the user. Null when another app opened. */
    var message by mutableStateOf<String?>(null); private set

    /** Before a new report: it needs a new agreement. A hand-off that runs opens no app and gives no text any more. It stays busy until its work ends. Do not call it from inside a hand-off. */
    fun reset() { running?.cancel(); isAgreed = false; message = null }

    /** Runs [handOff], which gives the text for the user or null. It does nothing before the user agreed and beside another hand-off. Launch a coroutine for each call: [reset] cancels it. */
    suspend fun run(handOff: suspend () -> String?) {
        if (!isAgreed || isBusy) return
        running = currentCoroutineContext().job; message = null
        try {
            val text = handOff()
            currentCoroutineContext().ensureActive() // after a reset the text belongs to an earlier report
            message = text
        } finally { running = null }
    }
}

/**
 * [handOff] for a page. When [isInFront] is false once the link is made, for example after Home, no other app opens and the calling coroutine ends.
 * The user can then tap again. [onRefused] runs when core gives no report, so that the page does not call it ready any more.
 */
suspend fun <L : Any> handOffInFront(isInFront: () -> Boolean, onRefused: () -> Unit, link: suspend () -> L?, start: (L) -> Boolean): String? = handOff({
    val made = link()
    currentCoroutineContext().ensureActive() // the page left, or it makes a new report: the refusal is not for that one
    if (made == null) onRefused() else if (!isInFront()) currentCoroutineContext().cancel()
    made
}, start)
