package nz.myinspection.app.feature.property

import java.lang.reflect.Proxy
import kotlin.test.*
import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy

/** What the question before a discard tells, and the answers of core to the discard and its undo. */
class DraftCallsTest {
    private val token = DiscardToken("i", "p", 7)
    private val active = CaptureReads { assertEquals("i", it); CaptureDraft(it, "p", "ROUTINE", 7, ItemPhotoPolicy.ADVERSE_ONLY, emptyList()) }
    private fun drafts(answer: (List<Any?>) -> Any) = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Drafts::class.java)) { _, method, args -> answer(listOf(method.name, *args)) } as Drafts

    @Test
    fun `the question names type, time and counts, and a draft that is gone or cannot be read has none`() {
        fun loss(vararg counts: Int) = readLoss(active, drafts { assertEquals(listOf<Any?>("counts", "i"), it); DraftCounts(counts[0], counts[1], counts[2]) }, "i")
        assertEquals(listOf("2 ratings, 1 photo and 0 notes.", "1 rating, 3 photos and 1 note.").map { "Routine inspection of ${shownTime(7)} with $it" }, listOf(loss(2, 1, 0), loss(1, 3, 1)))
        assertEquals(listOf(null, null), listOf(readLoss({ null }, drafts { DraftCounts(0, 0, 0) }, "i"), readLoss({ error("disk") }, drafts { DraftCounts(0, 0, 0) }, "i")))
        assertNull(readLoss(active, drafts { throw Error("rollback") }, "i"))
    }

    @Test
    fun `each answer that leaves the draft has its cause, and each message after a discard has its action`() {
        assertEquals(listOf(null, "This inspection is no longer a draft.", "Couldn’t discard the draft. Try again.", "Couldn’t discard the draft. Try again."),
            listOf(DiscardOutcome.Discarded(token), DiscardOutcome.NotDraft, DiscardOutcome.Unavailable, null).map { it.problem })
        assertEquals(listOf("Draft discarded" to "Undo", "Couldn’t restore the draft." to "Try again", "This draft can no longer be restored" to null), UndoOffer.entries.map { it.words to it.action })
    }

    @Test
    fun `a discard and a restore that throw have failed, and each answer of core comes through`() {
        val broken = drafts { throw Error("rollback") }
        assertEquals(listOf(null, RestoreResult.FAILED), listOf(broken.discardOrNull("i"), broken.restoreOrFail(token)))
        val core = drafts { if (it == listOf("discard", "i")) DiscardOutcome.NotDraft else if (it == listOf("restore", token)) RestoreResult.RESTORED else error("$it") }
        assertEquals(listOf<Any?>(DiscardOutcome.NotDraft, RestoreResult.RESTORED), listOf(core.discardOrNull("i"), core.restoreOrFail(token)))
    }
}
