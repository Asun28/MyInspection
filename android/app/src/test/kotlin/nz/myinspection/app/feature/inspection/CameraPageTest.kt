package nz.myinspection.app.feature.inspection

import java.lang.ref.WeakReference
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.inspection.PhotoProblem.*

/** The rules of the camera page with a camera and a store that answer when the test says so. A photo is a String here. */
class CameraPageTest {
    private class Run {
        var time = 7L; val times = mutableListOf<Long>(); val saved = mutableListOf<String>()
        val shots = List(4) { CompletableDeferred<String?>() }; val answers = List(4) { CompletableDeferred<PhotoProblem?>() }; var longest = CompletableDeferred<Unit>()
        val page = CameraPage<String>(CoroutineScope(Dispatchers.Unconfined), { time }, { longest.await() }) { saved += it; answers[saved.size - 1].await() }
        fun tap() = page.take { times += it; shots[times.size - 1].await() }
        fun state() = with(page) { listOfNotNull("busy".takeIf { isBusy }, failed, "added".takeIf { isAdded }, "missed".takeIf { isMissed }, "closed".takeIf { isClosed }, "ready".takeIf { canTake }) }
    }

    @Test fun `one tap takes and stores one photo with the time of the tap, and a tap before the answer of core does nothing`() = with(Run()) {
        assertEquals(listOf<Any>("ready"), state()); tap(); time = 8; tap(); assertEquals(listOf<Any>("busy"), state())
        shots[0].complete("a"); tap(); assertEquals(listOf<Any>("busy"), state())
        answers[0].complete(null); assertEquals(listOf<Any>("added", "ready"), state())
        tap(); assertEquals(listOf<Any>("busy"), state()); shots[1].complete("b"); answers[1].complete(null)
        assertEquals(listOf(7L, 8L) to listOf("a", "b"), times to saved)
    }

    @Test fun `a photo that core did not take stays for a second try, and the shutter waits for it`() = with(Run()) {
        tap(); shots[0].complete("a"); answers[0].complete(NOT_STORED); assertEquals(listOf<Any>("a" to NOT_STORED), state())
        tap(); page.retry(); page.retry(); assertTrue(page.isBusy); answers[1].complete(TOO_LARGE); assertEquals(listOf<Any>("a" to TOO_LARGE), state())
        page.retry(); answers[2].complete(null); page.retry(); assertEquals(listOf<Any>("added", "ready"), state())
        assertEquals(listOf(7L) to listOf("a", "a", "a"), times to saved)
    }

    @Test fun `a camera that gives no photo, or no answer in time, stores nothing and can take the next photo`() = with(Run()) {
        tap(); shots[0].complete(null); assertEquals(listOf<Any>("missed", "ready"), state())
        tap(); longest.complete(Unit); assertEquals(listOf<Any>("missed", "ready"), state())
        shots[1].complete("late"); longest = CompletableDeferred(); assertEquals(emptyList(), saved)
        tap(); shots[2].complete("c"); longest.complete(Unit); answers[0].complete(null)
        assertEquals(listOf<Any>("added", "ready", "c"), state() + saved)
    }

    @Test fun `Close waits for a capture and its save, a stored photo then ends the page, and each failure keeps it open`() {
        with(Run()) { tap(); page.close(); shots[0].complete("a"); assertEquals(listOf<Any>("busy"), state()); answers[0].complete(null); assertEquals(listOf<Any>("added", "closed"), state()); tap(); assertEquals(1, times.size) }
        with(Run()) {
            tap(); page.close(); shots[0].complete(null); assertEquals(listOf<Any>("missed", "ready"), state())
            tap(); shots[1].complete("b"); answers[0].complete(null); assertEquals(listOf<Any>("added", "ready"), state(), "the failure ended the first Close")
            tap(); shots[2].complete("c"); page.close(); answers[1].complete(NOT_STORED); assertEquals(listOf<Any>("c" to NOT_STORED), state())
            page.retry(); page.close(); answers[2].complete(NOT_STORED); assertFalse(page.isClosed); page.close(); page.retry()
            assertEquals(listOf<Any>("closed") to listOf("b", "c", "c"), state() to saved, "a photo that was given up is not stored")
        }
    }

    @Test fun `the page holds no photo that is stored, given up or late, and no camera without an answer`() {
        val made = mutableListOf<WeakReference<ByteArray>>(); var problem: PhotoProblem? = null; var limit = CompletableDeferred<Unit>(); val late = CompletableDeferred<Unit>(); var isEnded = false
        val page = CameraPage<ByteArray>(CoroutineScope(Dispatchers.Unconfined), { 0 }, { limit.await() }) { problem }
        fun photo() = ByteArray(5_000_000).also { made += WeakReference(it) }
        fun held(): List<Boolean> { repeat(5) { System.gc(); Thread.sleep(10) }; return made.map { it.get() != null } }
        page.take { photo() }; assertEquals(listOf(false), held(), "stored before the limit")
        problem = NOT_STORED; page.take { photo() }; assertEquals(listOf(false, true), held()); problem = null; page.retry(); assertEquals(listOf(false, false), held())
        page.take { withContext(NonCancellable) { late.await(); photo() } }; limit.complete(Unit); assertTrue(page.isMissed && page.canTake); late.complete(Unit); assertEquals(List(3) { false }, held())
        limit = CompletableDeferred(); page.take { try { awaitCancellation() } finally { isEnded = true } }; limit.complete(Unit); assertTrue(isEnded)
        limit = CompletableDeferred(); problem = NOT_STORED; page.take { photo() }; page.close(); assertEquals(List(4) { false }, held())
    }
}
