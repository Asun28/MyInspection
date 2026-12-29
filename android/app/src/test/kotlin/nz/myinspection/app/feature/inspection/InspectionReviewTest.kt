package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*
import nz.myinspection.core.capture.EvidenceGap.*

/** The texts of Review: what is missing in which room, how many items are complete, and what the one action says. */
class InspectionReviewTest {
    private fun item(id: String, status: String?, vararg gaps: EvidenceGap) = CaptureItem(id, "Item $id", emptyList(), status, null, gaps.toList())
    /** A draft whose rooms claim that all their items are complete, so only the gaps can tell otherwise. */
    private fun draft(vararg rooms: List<CaptureItem>) = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, rooms.mapIndexed { i, items ->
        CaptureRoom(RoomProgress("r$i", "R", "ROOM $i", items.size, items.size, false, true), items)
    })
    private fun review(vararg rooms: List<CaptureItem>) = draft(*rooms).review

    @Test
    fun `review lists each item with a gap under its room, and counts only the other items as complete`() {
        val review = review(listOf(item("a", "GOOD")), listOf(item("a", null, STATUS), item("b", "POOR", PHOTO, NOTE), item("c", "GOOD")), listOf(item("d", "GOOD", ROOM_PHOTO)))
        assertEquals(listOf(ReviewRoom("Room 1", listOf(ReviewRow("r1", "a", "Item a", "Not rated"), ReviewRow("r1", "b", "Item b", "Photo needed · Note needed"))),
            ReviewRoom("Room 2", listOf(ReviewRow("r2", "d", "Item d", "Room photo needed")))), review.rooms)
        assertEquals(listOf("2 of 5 items complete", "Review 3 missing items"), listOf(review.completion, review.action))
    }

    @Test
    fun `the action names one missing item, and reads Finish inspection only without one`() {
        assertEquals("Review 1 missing item", review(listOf(item("a", null, STATUS))).action)
        val complete = review(listOf(item("a", "GOOD")))
        assertEquals(listOf("1 of 1 item complete", "Finish inspection"), listOf(complete.completion, complete.action))
    }

    @Test
    fun `a complete draft tells how many items need attention, and the question names the inspection, its property and the effect`() {
        fun last(vararg status: String) = draft(status.mapIndexed { i, it -> CaptureItem("$i", "Item", listOf("GOOD", "FAIR", "POOR", "NOT_APPLICABLE"), it, null, emptyList()) }).readiness.last()
        assertEquals(listOf("No items need attention", "1 item needs attention", "2 items need attention"), listOf(last("GOOD", "NOT_APPLICABLE"), last("GOOD", "FAIR"), last("POOR", "FAIR")))
        assertEquals(listOf("All required evidence captured", "Saved on this device"), draft().readiness.dropLast(1))
        assertEquals("The routine inspection of 1 Rimu Road becomes read-only, with its ratings, notes and photos. Later changes are supplements.", draft().permanence("1 Rimu Road"))
        assertContains(draft().permanence(null), "of this property becomes")
    }

    @Test
    fun `a finish that ends in a throwable of the database library, which is no Exception, has no clear result`() {
        val core = object : InspectionFinalizer { override fun finalize(inspectionId: String): FinalizeCommandOutcome = throw Throwable("rollback") }
        assertEquals(FinishResult.FAILED, core.finish("i"))
    }

    @Test
    fun `the last room offers the review, and Fix opens the room of the row at its item, which takes the focus`() {
        val open = draft(listOf(item("a", "GOOD")), listOf(item("a", "GOOD"), item("b", "POOR", PHOTO)))
        assertEquals(listOf("Review 1 missing item", "Review inspection"), listOf(open.reviewLabel, draft(listOf(item("a", "GOOD"))).reviewLabel))
        val place = open.review.rooms.single().rows.single().place
        assertEquals(CapturePlace("r1", "b", 0, "b", null), place.within(open))
        assertEquals("b", place.focus(listOf("a", "b"), listOf("a", "b")))
    }
}
