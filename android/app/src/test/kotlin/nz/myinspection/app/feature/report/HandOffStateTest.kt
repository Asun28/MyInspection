package nz.myinspection.app.feature.report

import kotlin.test.*
import kotlinx.coroutines.*

class HandOffStateTest {
    @Test
    fun `nothing leaves the app before the user agreed, and one hand-off runs at a time`() = runBlocking {
        val state = HandOffState(); val slow = CompletableDeferred<String?>(); val runs = mutableListOf<Int>()
        state.run { runs += 1; "a" }
        assertEquals(listOf(emptyList<Int>(), false, null), listOf(runs, state.isBusy, state.message))
        state.isAgreed = true
        launch(Dispatchers.Unconfined) { state.run { runs += 2; slow.await() } }
        state.run { runs += 3; "b" }
        assertEquals(listOf(listOf(2), true, null), listOf(runs, state.isBusy, state.message))
        slow.complete("c"); yield()
        assertEquals(false to "c", state.isBusy to state.message)
        val left = launch(Dispatchers.Unconfined) { state.run { awaitCancellation() } }
        assertEquals(true to null, state.isBusy to state.message, "the earlier text is gone")
        left.cancelAndJoin()
        assertEquals(listOf(false, null, true), listOf(state.isBusy, state.message, state.isAgreed), "the user left the page")
        state.run { "d" }; state.reset()
        assertEquals(false to null, state.isAgreed to state.message, "the next report needs a new agreement")
        state.isAgreed = true
        val saved = CompletableDeferred<String?>()
        val old = launch(Dispatchers.Unconfined) { state.run { withContext(NonCancellable) { saved.await() } } } // blocking work goes on after a cancel
        state.reset(); state.isAgreed = true
        state.run { runs += 4; "e" }
        assertEquals(listOf(listOf(2), true, null), listOf(runs, state.isBusy, state.message), "the hand-off of the earlier report still ends")
        saved.complete("f"); old.join()
        assertEquals(false to null, state.isBusy to state.message, "the text of the earlier report is not for the next one")
    }

    @Test
    fun `no other app opens over a page that is not in front, and the user can tap again`() = runBlocking {
        val state = HandOffState().apply { isAgreed = true }; val opened = mutableListOf<String>(); var refused = 0
        val page = CoroutineScope(Dispatchers.Unconfined + Job(coroutineContext.job)) // as rememberCoroutineScope: a failed child would end it
        fun tap(isInFront: Boolean, link: suspend () -> String?) = page.launch { state.run { handOffInFront({ isInFront }, { refused++ }, link) { opened += it; true } } }
        tap(isInFront = false) { "a" }.join()
        assertEquals(listOf(emptyList<String>(), false, null, true), listOf(opened, state.isBusy, state.message, page.isActive))
        tap(isInFront = true) { "b" }.join()
        assertEquals(listOf("b") to 0, opened to refused)
        for (link in listOf("c", null)) { // the page makes a new report, and the user agrees again, before the link of the earlier one is ready
            val slow = CompletableDeferred<String?>()
            val old = tap(isInFront = true) { withContext(NonCancellable) { slow.await() } }
            state.reset(); state.isAgreed = true
            slow.complete(link); old.join()
            assertEquals(listOf(listOf("b"), 0, false, null), listOf(opened, refused, state.isBusy, state.message))
        }
        for (isInFront in listOf(true, false)) {
            tap(isInFront) { null }.join()
            assertEquals("The app couldn’t verify the report again, so no other app opened.", state.message)
        }
        assertEquals(listOf("b") to 2, opened to refused)
        tap(isInFront = true) { "d" }.join()
        assertEquals(listOf(listOf("b", "d"), null), listOf(opened, state.message))
        page.cancel()
    }
}
