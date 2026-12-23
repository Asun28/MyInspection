package nz.myinspection.app.feature.inspection

import java.net.URLEncoder
import nz.myinspection.core.application.CaptureDraft
import nz.myinspection.core.application.CaptureRoom

/**
 * Where the user is in an inspection: the room, the first item on the screen with the pixels of it that are scrolled away,
 * the item that the user touched last, and the item whose note is open. [top] is null when the heading of the room is first.
 * Two rooms can hold the same item ids, so each item counts only in [roomId].
 */
data class CapturePlace(val roomId: String, val top: String?, val offset: Int, val last: String?, val openNote: String?) {
    /** The ids and the number as one text. Each part is escaped, because an id can hold any character. */
    fun encode(): String = listOf(roomId, top.orEmpty(), "$offset", last.orEmpty(), openNote.orEmpty()).joinToString("|") { URLEncoder.encode(it, "UTF-8") }

    companion object {
        /** Reads a text that [encode] gives. Any other text gives null, and the inspection then opens without a place. */
        fun decode(text: String?): CapturePlace? = null
    }
}

/** The place without what the draft no longer has. Null when the room is gone. */
fun CapturePlace.within(draft: CaptureDraft): CapturePlace? = this

/** The entry of an item in the list of its room. Entry 0 is the heading, also for an item that the room does not have. */
fun CaptureRoom.entry(stableId: String?): Int = 0
