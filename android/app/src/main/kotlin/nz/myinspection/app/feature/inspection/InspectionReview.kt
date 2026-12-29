package nz.myinspection.app.feature.inspection

import nz.myinspection.core.application.CaptureDraft

/** One item that still needs evidence, with its ids and the words for what is missing. */
data class ReviewRow(val roomId: String, val stableId: String, val text: String, val missing: String) {
    /** Where the capture page opens for `Fix`: this item is the first on the screen and takes the focus. */
    val place: CapturePlace get() = CapturePlace(roomId, stableId, 0, stableId, null)
}

/** The rows of one room, under the name of the room. */
data class ReviewRoom(val name: String, val rows: List<ReviewRow>)

/** What Review tells about a draft: its number of items, and the rooms with missing evidence. Finalize checks more, so a review without missing evidence does not promise that core finishes the draft. */
data class InspectionReview(val total: Int, val rooms: List<ReviewRoom>) {
    val missing: Int get() = rooms.sumOf { it.rows.size }
    /** How many of all items have no gap, in words. */
    val completion: String get() = "${total - missing} of $total ${if (total == 1) "item" else "items"} complete"
    /** The label of the one action. */
    val action: String get() = when (missing) {
        0 -> "Finish inspection"
        1 -> "Review 1 missing item"
        else -> "Review $missing missing items"
    }
}

/** The label of the action that opens Review from the last room. */
val CaptureDraft.reviewLabel: String get() = review.run { if (missing == 0) "Review inspection" else action }

/** What a draft without missing evidence tells before the user finishes it. */
val CaptureDraft.readiness: List<String> get() = listOf("All required evidence captured", "Saved on this device", when (val n = rooms.sumOf { room -> room.items.count { it.status in it.adverse(type) } }) {
    0 -> "No items need attention"
    1 -> "1 item needs attention"
    else -> "$n items need attention"
})

/** What the user confirms: the inspection, its property and the effect. */
fun CaptureDraft.permanence(address: String?): String =
    "The ${type.lowercase()} inspection of ${address ?: "this property"} becomes read-only, with its ratings, notes and photos. Later changes are supplements."

/** The review of the draft. Only the gaps that core gives count, so a rated item without its photo has missing evidence. */
val CaptureDraft.review: InspectionReview get() = InspectionReview(rooms.sumOf { it.items.size }, rooms.map { room ->
    ReviewRoom(room.name, room.items.mapNotNull { item -> item.missing?.let { ReviewRow(room.progress.roomInstanceId, item.stableId, item.text, it) } })
}.filter { it.rows.isNotEmpty() })
