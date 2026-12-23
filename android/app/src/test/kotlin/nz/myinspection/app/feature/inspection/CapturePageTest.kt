package nz.myinspection.app.feature.inspection

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*

/** The draft and the status saves of the capture page, with a store that answers when the test says so. */
class CapturePageTest {
    /** A draft with the item `wall` in each of two rooms, r0 and r1. */
    private fun draft(vararg notes: String) = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, notes.mapIndexed { i, note ->
        CaptureRoom(RoomProgress("r$i", "R", "R", 1, 0, false, true), listOf(CaptureItem("wall", "Wall", listOf("GOOD", "FAIR"), "GOOD", note, emptyList())))
    })
    private val before = draft("A crack", "A stain")
    private val after = draft("A crack", "A dry stain")

    private data class Step(val name: String) : CaptureStep

    private inner class Run {
        val saved = mutableListOf<RoomSave>()
        val answers = List(4) { CompletableDeferred<Boolean>() }
        var stored: CaptureDraft? = before
        var reading = CompletableDeferred(Unit)
        val page = CapturePage(CoroutineScope(Dispatchers.Unconfined), { reading.await(); stored }) { saved += it; answers[saved.size - 1].await() }
        fun last() = saved.last().let { listOf<Any>(it.inspectionId, it.roomInstanceId, it.answers.single()) }
    }

    @Test
    fun `a status is stored once with the note of its own item, and the page then waits for the draft that core gives`() = with(Run()) {
        assertEquals(before, page.draft)
        listOf("r1 wall GOOD", "r9 wall FAIR", "r1 roof FAIR", "r1 wall FAIR", "r1 wall FAIR").map { it.split(" ") }.forEach { (room, item, status) -> page.rate(room, item, status) }
        assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A stain")), last())
        stored = after; reading = CompletableDeferred()
        answers[0].complete(true)
        page.rate("r1", "wall", "FAIR")
        assertEquals(listOf(1, false), listOf(saved.size, page.canLeave))
        reading.complete(Unit)
        assertEquals(listOf(after, true), listOf(page.draft, page.canLeave))
        page.rate("r1", "wall", "FAIR")
        assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A dry stain")), last())
    }

    @Test
    fun `a failed save shows what core holds and keeps the page until the save is confirmed or given up`() = with(Run()) {
        page.rate("r0", "wall", "FAIR")
        stored = after; answers[0].complete(false)
        assertEquals(listOf(after, false, false), listOf(page.draft, page.isBusy, page.canLeave))
        page.rate("r1", "wall", "FAIR")
        page.retry(); page.retry(); answers[1].complete(false)
        assertEquals(listOf(saved[0], saved[0], false), saved + page.canLeave)
        page.retry(); answers[2].complete(true)
        assertTrue(page.canLeave)
        with(Run()) { page.rate("r0", "wall", "FAIR"); answers[0].complete(false); page.keepRecorded(); assertTrue(page.canLeave) }
    }

    @Test
    fun `a step goes when a save starts and comes back after it, and any screen can then do it`() = with(Run()) {
        page.ask(Step("room")); assertEquals<CaptureStep?>(Step("room"), page.step)
        page.rate("r0", "wall", "FAIR"); assertNull(page.step)
        page.stepDone(); reading = CompletableDeferred(); answers[0].complete(true); assertNull(page.step)
        reading.complete(Unit); assertEquals<CaptureStep?>(Step("room"), page.step)
        page.stepDone(); page.reread(); assertNull(page.step)
        page.rate("r1", "wall", "FAIR"); page.ask(Step("room")); page.ask(Step("leave")); answers[1].complete(true)
        assertEquals<CaptureStep?>(Step("leave"), page.step)
    }

    @Test
    fun `a failed save holds the step until a second try is stored or the user gives the save up`() = with(Run()) {
        page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); stored = null; answers[0].complete(false)
        page.ask(Step("room"))
        assertEquals(listOf(null, null, before), listOf(page.step, page.draft, page.lastDraft))
        stored = before; page.retry(); answers[1].complete(true)
        assertEquals<CaptureStep?>(Step("leave"), page.step)
        page.stepDone(); page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); stored = after; answers[2].complete(false)
        page.retry(); answers[3].complete(false)
        assertEquals(listOf(null, after, before), listOf(page.step, page.draft, page.lastDraft))
        page.keepRecorded(); assertEquals(listOf(Step("leave"), after), listOf(page.step, page.lastDraft))
    }

    @Test
    fun `a read that throws in core ends without a draft, so the page is not busy for ever`() {
        val page = CapturePage(CoroutineScope(Dispatchers.Unconfined), { readCapture({ throw IllegalStateException("disk") }, "i") }) { false }
        assertEquals(listOf(null, false), listOf(page.draft, page.isBusy))
    }

    @Test
    fun `a read without a draft can run again`() = with(Run()) {
        stored = null; page.reread()
        assertEquals(listOf(null, false, before), listOf(page.draft, page.isBusy, page.lastDraft))
        stored = after; page.reread()
        assertEquals(after, page.draft)
    }

    @Test
    fun `only an answer that core confirms counts as stored`() {
        val outcomes = listOf<() -> SaveOutcome>({ SaveOutcome.Saved }, { SaveOutcome.Rejected(SaveRejection.InvalidAnswer) }, { SaveOutcome.Unavailable }, { throw IllegalStateException("disk") })
        assertEquals(listOf(true, false, false, false), outcomes.map { core -> RoomSaver { core() }.stores(RoomSave("i", "r", listOf(ItemAnswer("wall", "FAIR", null)))) })
    }
}
