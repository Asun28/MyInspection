package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*
import nz.myinspection.core.capture.EvidenceGap.*

/** The texts of Review: what is missing in which room, how many items are complete, and what the one action says. */
class InspectionReviewTest {
    private fun item(id: String, status: String?, vararg gaps: EvidenceGap) = CaptureItem(id, "Item $id", emptyList(), status, null, gaps.toList())
    /** The review of a draft whose rooms claim that all their items are complete, so only the gaps can tell otherwise. */
    private fun review(vararg rooms: List<CaptureItem>) = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, rooms.mapIndexed { i, items ->
        CaptureRoom(RoomProgress("r$i", "R", "ROOM $i", items.size, items.size, false, true), items)
    }).review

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
}
