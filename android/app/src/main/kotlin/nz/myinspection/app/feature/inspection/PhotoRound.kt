package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import nz.myinspection.core.application.*

/** What the button of a photo run says for [count] items. */
fun photographLabel(count: Int): String = "Photograph $count ${if (count == 1) "item" else "items"}"

/** The photo run of a room with the items that core lists now. [rateOk] is the stored choice `Rate OK on photo`. Null without an item and after a failed read. Blocking: call it off the main thread. */
fun PhotoRun.round(inspectionId: String, roomId: String, rateOk: Boolean): PhotoRound? = try {
    items(inspectionId, roomId).map { it.stableId }.takeIf { it.isNotEmpty() }?.let { PhotoRound(roomId, it, rateOk) }
} catch (e: Exception) { null }

/** One photo run: [items] in the order of core at its start, at most one photo for each. The camera page calls it on the main thread. It holds no activity, and it keeps its place for as long as the page keeps it. */
class PhotoRound(private val roomId: String, private val items: List<String>, private val rateOk: Boolean) {
    private var index by mutableIntStateOf(0)
    private var photographed by mutableIntStateOf(0)
    /** The item that the next photo is for. Null after the last one. */
    val pick: PhotoPick? get() = items.getOrNull(index)?.let { PhotoPick(roomId, it, "") }

    /** Gives the current item and the rating choice to [store], and goes to the next item when core has the photo. After a problem the item stays, so a second try is for the same item. */
    suspend fun save(store: suspend (pick: PhotoPick, rateOk: Boolean) -> PhotoProblem?): PhotoProblem? {
        val at = index
        val problem = store(pick ?: return PhotoProblem.NOT_STORED, rateOk)
        if (problem == null && index == at) { index++; photographed++ }
        return problem
    }

    /** Goes to the next item without a photo. Does nothing while [camera] takes or saves a photo, while a failed one waits, and after the page closed. */
    fun skip(camera: CameraPage<*>) { if (camera.canTake) index++ }

    /** The current item with its place, such as `Oven, 3 of 12`, and after the last item how many have a photo. [draft] gives the name of the item. */
    fun words(draft: CaptureDraft?): String {
        val now = pick
        return when {
            now != null -> listOfNotNull(draft.target(now), "${index + 1} of ${items.size}").joinToString(", ")
            photographed < items.size -> "$photographed of ${items.size} items photographed"
            else -> if (items.size == 1) "1 item photographed" else "All ${items.size} items photographed"
        }
    }
}
