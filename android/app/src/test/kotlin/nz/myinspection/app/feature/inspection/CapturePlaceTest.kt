package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.capture.RoomProgress

/** The place where the user left an inspection. */
class CapturePlaceTest {
    private val place = CapturePlace("r1", "floor", 40, "wall", "door")
    private val heading = CapturePlace("r1", null, 0, null, null)
    private fun room(id: String, vararg items: String) = CaptureRoom(RoomProgress(id, id, id, items.size, 0, false, true),
        items.map { CaptureItem(it, it, emptyList(), null, null, emptyList()) })
    private fun draft(vararg rooms: CaptureRoom) = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, rooms.toList())

    @Test
    fun `a place comes back from its text`() {
        assertEquals(listOf("r1|floor|40|wall|door", "r1||0||"), listOf(place, heading).map { it.encode() })
        val anyId = CapturePlace("r|1", "50% a+b", 7, "|", "Tür %7C")
        listOf(place, heading, anyId, heading.copy(openNote = "wall")).forEach { assertEquals(it, CapturePlace.decode(it.encode())) }
    }

    @Test
    fun `any other text gives no place`() = listOf(null, "", "r1|floor", "r1|floor|40|wall|door|x", "|floor|40|wall|door", "+|floor|40|wall|door",
        "r1|floor||wall|door", "r1|floor|x|wall|door", "r1|floor|-1|wall|door", "r1|floor|040|wall|door", "r1|%7|40|wall|door", "r1|%FF|40|wall|door").forEach { assertNull(CapturePlace.decode(it), it) }

    @Test
    fun `a place keeps only what its own room still has`() {
        assertEquals(place, place.within(draft(room("r0"), room("r1", "wall", "door", "floor"))))
        assertEquals(CapturePlace("r1", null, 0, "wall", "door"), place.within(draft(room("r0", "floor"), room("r1", "wall", "door"))))
        assertEquals(CapturePlace("r1", "floor", 40, null, "door"), place.within(draft(room("r0", "wall"), room("r1", "door", "floor"))))
        assertEquals(CapturePlace("r1", "floor", 40, "wall", null), place.within(draft(room("r0", "door"), room("r1", "wall", "floor"))))
        assertEquals(place.copy(top = null), place.copy(top = null).within(draft(room("r1", "wall", "door"))))
        assertNull(place.within(draft(room("r0", "wall", "door", "floor"))))
    }

    @Test
    fun `the place of a room starts at its first item on the screen, and takes the last item and the open note only of that room`() {
        fun note(room: String) = NoteEdit(room, ItemAnswer("door", "GOOD", null), "")
        val room = room("r1", "wall", "floor", "door")
        assertEquals(listOf(place, heading), listOf(room.place(2, 40, "r1" to "wall", note("r1")), room.place(0, 0, "r0" to "wall", note("r0"))))
    }

    @Test
    fun `the focus goes to the last item when its name is on the screen, else to the first item that can take it`() = assertEquals(listOf("wall", "door", "floor", null),
        listOf(listOf("floor", "door", "wall") to listOf("door", "wall"), listOf("floor", "door") to listOf("door"), listOf("floor", "wall") to emptyList(), emptyList<String>() to emptyList()).map { (onScreen, named) -> place.focus(onScreen, named) })

    @Test
    fun `the heading is the first entry of a room`() = assertEquals(listOf(1, 2, 0, 0), listOf("wall", "floor", "gone", null).map(room("r", "wall", "floor")::entry))
}
