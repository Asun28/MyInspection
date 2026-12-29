package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*

/** The camera for one room or one item: one photo at a time, from the tap to the answer of core. [P] is a taken photo in memory. The page holds no activity, so a rotation loses no photo that is on its way to core. [scope] outlives the page, is never cancelled and runs on the main thread, where the screen also calls the page.
 * [now] gives the time of the tap. [save] blocks no thread, gives a problem when core did not take a photo, and does not throw. A camera without an answer after [longest] took nothing, so it cannot hold the exit. */
class CameraPage<P : Any>(private val scope: CoroutineScope, private val now: () -> Long, private val longest: suspend () -> Unit = { delay(10_000) }, private val save: suspend (P) -> PhotoProblem?) {
    /** True from the shutter to the answer of core, and during a second try. */
    var isBusy by mutableStateOf(false)
        private set
    /** The taken photo that core did not store. It stays for a second try until core has it or the page closes. */
    var failed by mutableStateOf<Pair<P, PhotoProblem>?>(null)
        private set
    /** True after a stored photo, until the next one. */
    var isAdded by mutableStateOf(false)
        private set
    /** True when the last tap gave no photo. */
    var isMissed by mutableStateOf(false)
        private set
    /** True when the screen can leave. */
    var isClosed by mutableStateOf(false)
        private set
    private var isClosing = false
    /** False during a capture or a save and while a failed photo waits, so a second tap takes no photo. */
    val canTake: Boolean get() = !isBusy && failed == null && !isClosed

    /** Takes one photo with [capture] and stores it. [capture] gets the time of this tap and gives null when the camera took nothing. It blocks no thread and does not throw. */
    fun take(capture: suspend (takenAtMs: Long) -> P?) {
        if (!canTake) return
        val takenAtMs = now()
        work {
            val answer = CompletableDeferred<P?>() // takes the first answer only
            val shot = scope.launch { answer.complete(capture(takenAtMs)) }
            val limit = scope.launch { longest(); answer.complete(null) }
            val photo = answer.await()
            shot.cancel(); limit.cancel() // so neither holds the camera or the photo
            if (photo == null) isMissed = true else store(photo)
        }
    }

    /** Stores the failed photo again, with the time of its tap. */
    fun retry() { failed?.let { (photo) -> if (!isBusy) work { store(photo) } } }

    /** Leaves at once, and gives a failed photo up. During a capture or a save it waits: a stored photo ends the page, and a failure keeps it open. */
    fun close() { if (isBusy) isClosing = true else { isClosed = true; failed = null } }

    private suspend fun store(photo: P) { failed = save(photo)?.let { photo to it }; isAdded = failed == null }

    private fun work(step: suspend () -> Unit) {
        isBusy = true; isAdded = false; isMissed = false
        scope.launch { step(); isBusy = false; isClosed = isClosing && isAdded; isClosing = false }
    }
}
