package nz.myinspection.app.feature.property

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.property.UndoOffer.*
import nz.myinspection.core.application.*

/** The question before a discard, the one discard of it, and the undo while its time runs. */
class DraftDiscardingTest {
    private val token = DiscardToken("i", "p", 7)

    /** One property page. Each list holds the calls in order, and a test completes them. */
    private class Page {
        val discards = mutableListOf<Pair<String, CompletableDeferred<DiscardOutcome?>>>(); val restores = mutableListOf<Pair<DiscardToken, CompletableDeferred<RestoreResult>>>(); val times = mutableListOf<CompletableDeferred<Unit>>()
        val rules = DraftDiscarding(CoroutineScope(Dispatchers.Unconfined), { CompletableDeferred<Unit>().also(times::add).await() },
            { id -> CompletableDeferred<DiscardOutcome?>().also { discards += id to it }.await() }, { token -> CompletableDeferred<RestoreResult>().also { restores += token to it }.await() })
        fun discard(outcome: DiscardOutcome?) { rules.ask("i"); rules.discard(); discards.lastOrNull()?.second?.complete(outcome) }
        fun undo(result: RestoreResult) { rules.undo(); restores.lastOrNull()?.second?.complete(result) }
    }

    @Test
    fun `two taps make one discard, a failure keeps the question with its cause, and Keep draft discards nothing`() {
        val page = Page(); val rules = page.rules
        rules.ask("i"); rules.keep(); rules.discard(); assertEquals(listOf(null, 0), listOf(rules.asked, page.discards.size))
        rules.ask("i"); rules.ask("j"); repeat(2) { rules.discard() }; rules.keep(); assertEquals(listOf("i", true, listOf("i")), listOf(rules.asked, rules.isBusy, page.discards.map { it.first }))
        page.discards.last().second.complete(null); assertEquals(listOf<Any?>("i", "Couldn’t discard the draft. Try again.", false, null), listOf(rules.asked, rules.problem, rules.isBusy, rules.offer))
        page.discard(DiscardOutcome.NotDraft); assertEquals("This inspection is no longer a draft.", rules.problem)
        rules.discard(); assertNull(rules.problem); page.discards.last().second.complete(DiscardOutcome.Unavailable); assertEquals("Couldn’t discard the draft. Try again.", rules.problem)
        rules.keep(); assertNull(rules.problem)
        page.discard(DiscardOutcome.Discarded(token)); assertEquals(listOf<Any?>(null, DISCARDED, 4), listOf(rules.asked, rules.offer, rules.answers))
    }

    @Test
    fun `Undo restores the discarded draft once, and a failed restore can run again until the undo time ends`() {
        val page = Page(); val rules = page.rules
        page.discard(DiscardOutcome.Discarded(token)); page.undo(RestoreResult.FAILED); assertEquals(FAILED, rules.offer)
        repeat(2) { rules.undo() }; rules.ask("j"); assertEquals(listOf(null, listOf(token, token)), listOf(rules.asked, page.restores.map { it.first }))
        page.restores.last().second.complete(RestoreResult.RESTORED); rules.undo(); assertEquals(listOf<Any?>(null, 2, 3), listOf(rules.offer, page.restores.size, rules.answers))
        page.discard(DiscardOutcome.Discarded(token)); page.times[0].complete(Unit); assertEquals(DISCARDED, rules.offer) // the first discard ends no later offer
        page.undo(RestoreResult.WINDOW_ENDED); rules.undo(); assertEquals(listOf<Any?>(ENDED, 3), listOf(rules.offer, page.restores.size))
        page.times.last().complete(Unit); assertEquals(listOf<Any?>(null, 3), listOf(rules.offer, page.times.size)) // one time for each discard and one for ENDED
    }

    @Test
    fun `the undo time ends the offer, a failed restore then reads as ended, and a new question ends an earlier offer`() {
        fun page() = Page().also { it.discard(DiscardOutcome.Discarded(token)) }
        page().run { times[0].complete(Unit); rules.undo(); assertEquals(listOf<Any?>(null, 0), listOf(rules.offer, restores.size)) }
        page().run { undo(RestoreResult.FAILED); times[0].complete(Unit); rules.undo(); assertEquals(listOf<Any?>(ENDED, 1), listOf(rules.offer, restores.size)); times.last().complete(Unit); assertNull(rules.offer) }
        for ((result, offer) in listOf(RestoreResult.FAILED to ENDED, RestoreResult.RESTORED to null))
            page().run { rules.undo(); times[0].complete(Unit); assertEquals(DISCARDED, rules.offer); restores[0].second.complete(result); assertEquals(offer, rules.offer) }
        page().run { rules.ask("j"); rules.undo(); assertEquals(listOf<Any?>("j", null, 0), listOf(rules.asked, rules.offer, restores.size)) }
    }
}
