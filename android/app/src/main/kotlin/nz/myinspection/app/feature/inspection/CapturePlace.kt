package nz.myinspection.app.feature.inspection

import java.net.URLDecoder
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
        fun decode(text: String?): CapturePlace? = try {
            val parts = text.orEmpty().split("|").map { URLDecoder.decode(it, "UTF-8") }
            if (parts.size != 5 || parts[0].isBlank()) null
            else CapturePlace(parts[0], parts[1].ifEmpty { null }, parts[2].toInt(), parts[3].ifEmpty { null }, parts[4].ifEmpty { null }).takeIf { it.offset >= 0 && it.encode() == text }
        } catch (e: IllegalArgumentException) {
            null // a broken escape, or no number
        }
    }
}

/** The place without what the draft no longer has. Null when the room is gone. */
fun CapturePlace.within(draft: CaptureDraft): CapturePlace? {
    val ids = draft.rooms.find { it.progress.roomInstanceId == roomId }?.items?.map { it.stableId } ?: return null
    return copy(top = top.takeIf { it in ids }, offset = if (top == null || top in ids) offset else 0, last = last.takeIf { it in ids }, openNote = openNote.takeIf { it in ids })
}

/** The place in this room when its list starts at [entry], with [offset] pixels of it scrolled away. [last] is a room and an item, and both it and [note] count only in this room. */
fun CaptureRoom.place(entry: Int, offset: Int, last: Pair<String, String>?, note: NoteEdit?): CapturePlace {
    val id = progress.roomInstanceId
    return CapturePlace(id, items.getOrNull(entry - 1)?.stableId, offset, last?.takeIf { it.first == id }?.second, note?.takeIf { it.roomId == id }?.stored?.stableId)
}

/** The item that takes the focus: the one that the user touched last if its name is on the screen, else the first with its name there, else the first item there. */
fun CapturePlace.focus(onScreen: List<String>, named: List<String>): String? = last?.takeIf { it in named } ?: named.firstOrNull() ?: onScreen.firstOrNull()

/** The entry of an item in the list of its room. Entry 0 is the heading, also for an item that the room does not have. */
fun CaptureRoom.entry(stableId: String?): Int = 1 + items.indexOfFirst { it.stableId == stableId }
