package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.core.application.CaptureDraft
import nz.myinspection.core.application.CaptureItem
import nz.myinspection.core.application.CaptureRoom
import nz.myinspection.core.application.ItemAnswer
import nz.myinspection.core.application.RoomSave
import nz.myinspection.core.capture.EvidenceGap
import nz.myinspection.core.capture.EvidenceGap.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.capture.RoomProgress
import nz.myinspection.core.phrase.PhraseDomains

/** The texts of the capture page and the room that it opens. */
class CaptureStateTest {
    private fun room(id: String, vararg gaps: List<EvidenceGap>) = CaptureRoom(RoomProgress("room-$id", "key-$id", id, gaps.size, 0, false, true),
        gaps.mapIndexed { i, it -> CaptureItem("$id-$i", "Item $i", emptyList(), null, null, it) })

    private fun draft(vararg rooms: CaptureRoom) = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.EVERY_RATED_ITEM, rooms.toList())

    @Test
    fun `a draft opens at the chosen room, else at the first room with a gap, else at the first room`() {
        val draft = draft(room("A", emptyList()), room("B", emptyList(), listOf(NOTE)), room("C", listOf(STATUS)))
        assertEquals(listOf(1, 0, 2, 1), listOf(null, "room-A", "room-C", "gone").map(draft::roomIndex))
        assertEquals(1, draft.firstOpenRoom)
        val complete = draft(room("A", emptyList()), room("B", emptyList()))
        assertNull(complete.firstOpenRoom)
        assertEquals(0, complete.roomIndex(null))
    }

    @Test
    fun `the missing evidence counts each gap, and a room photo once for its room`() {
        assertEquals("3 ratings · 3 photos · 1 note missing", draft(room("A", listOf(STATUS, ROOM_PHOTO), listOf(STATUS, ROOM_PHOTO)),
            room("B", listOf(PHOTO, NOTE), listOf(PHOTO)), room("C", listOf(STATUS))).missing)
        assertEquals("1 photo missing", draft(room("A", listOf(ROOM_PHOTO), emptyList())).missing)
        assertNull(draft(room("A", emptyList())).missing)
    }

    @Test
    fun `an item names each of its gaps in the order of core`() {
        val items = room("A", listOf(STATUS, ROOM_PHOTO), listOf(PHOTO, NOTE), emptyList()).items
        assertEquals(listOf("Not rated · Room photo needed", "Photo needed · Note needed", null), items.map { it.missing })
    }

    @Test
    fun `rooms and statuses read as words, and the OK status of each type reads OK`() {
        assertEquals(listOf("Kitchen-dining", "Bedroom 2"), listOf("KITCHEN-DINING", "BEDROOM 2").map { room(it).name })
        assertEquals(listOf("OK", "Fair", "Not applicable"), listOf("GOOD", "FAIR", "NOT_APPLICABLE").map { statusWord("ROUTINE", it) })
        assertEquals("OK", statusWord("ANNUAL", "NO_ISSUE"))
    }

    @Test
    fun `a rated item reads its status and its gaps`() {
        val item = room("A", listOf(PHOTO, NOTE)).items.single().copy(status = "FAIR")
        assertEquals(listOf("Fair · Photo needed · Note needed", "OK"), listOf(item, item.copy(status = "GOOD", gaps = emptyList())).map { it.summary("ROUTINE") })
    }

    @Test
    fun `Needs attention offers only the adverse statuses that the item allows`() {
        val item = room("A", emptyList()).items.single().copy(allowedStatuses = listOf("GOOD", "POOR", "FAIR", "NOT_APPLICABLE"))
        assertEquals(listOf("POOR", "FAIR"), item.adverse("ROUTINE"))
    }

    @Test
    fun `each phrase category has a heading in words`() =
        assertEquals(listOf("General", "Wear", "Damage", "Cleaning", "Action needed", "Healthy homes"), PhraseDomains.CATEGORIES.map(::phraseGroup))

    @Test
    fun `a failed save names its status or the note, its item and its room`() {
        val draft = draft(room("A", emptyList()), room("B", emptyList(), emptyList()))
        assertEquals(listOf("Couldn’t save Fair for Item 1 in B.", "Couldn’t save Fair."), listOf("B-1", "gone").map { draft.failure(RoomSave("i", "room-B", listOf(ItemAnswer(it, "FAIR", null))), isNote = false) })
        assertEquals("Couldn’t save the note for Item 1 in B. Keep recorded note closes the editor and discards any changes not already recorded.", draft.failure(RoomSave("i", "room-B", listOf(ItemAnswer("B-1", "FAIR", null))), isNote = true))
    }

    @Test
    fun `an inspection that is no draft and a failed read give nothing`() {
        assertEquals(draft(), readCapture({ draft().takeIf { _ -> it == "i" } }, "i"))
        assertNull(readCapture({ null }, "i"))
        assertNull(readCapture({ draft() }, null))
        assertNull(readCapture({ throw IllegalStateException("disk") }, "i"))
    }
}
