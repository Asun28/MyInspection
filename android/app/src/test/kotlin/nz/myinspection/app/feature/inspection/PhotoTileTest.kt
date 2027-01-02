package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*
import nz.myinspection.core.capture.EvidenceGap.*
import nz.myinspection.core.media.PhotoSource

/** Which photos the tile of an item shows, what an empty tile says, and the words of a photo. */
class PhotoTileTest {
    private fun item(id: String, vararg gaps: EvidenceGap, usesRoomPhoto: Boolean = false) = CaptureItem(id, id, emptyList(), null, null, gaps.toList(), usesRoomPhoto)
    private fun photo(id: String, stableId: String?, source: PhotoSource = PhotoSource.CAMERA, at: Long? = 7, marked: Boolean = false) = StoredPhoto(id, stableId, "photos/$id.jpg", source, at, marked)
    private fun room(id: String) = CaptureRoom(RoomProgress(id, "ROOM", "ROOM", 0, 0, false, true), emptyList())
    private fun CaptureItem.photoTile(photos: List<StoredPhoto>?) = room("r").photoTile(this, RoomPhotos("r", photos))
    private val kitchen = listOf(photo("1", "oven"), photo("2", null), photo("3", "sink"), photo("4", null), photo("5", "oven"))

    @Test
    fun `an item shows its own photos and an item with the room photo shows those of the room, each in the order of core`() {
        assertEquals<PhotoTile?>(PhotoTile.Filled(listOf(kitchen[0], kitchen[4])), item("oven").photoTile(kitchen))
        assertEquals<PhotoTile?>(PhotoTile.Filled(listOf(kitchen[1], kitchen[3])), item("room", usesRoomPhoto = true).photoTile(kitchen))
        assertEquals<PhotoTile?>(PhotoTile.Filled(listOf(kitchen[2])), item("sink", PHOTO).photoTile(kitchen), "the photo came after the read of the gaps")
    }

    @Test
    fun `an empty tile is required only where core reports a missing photo`() {
        for (photos in listOf(emptyList(), kitchen)) {
            assertEquals<PhotoTile?>(PhotoTile.Empty(isRequired = true), item("tap", STATUS, PHOTO).photoTile(photos))
            assertEquals<PhotoTile?>(PhotoTile.Empty(isRequired = false), item("tap", STATUS, NOTE).photoTile(photos), "room photos belong to another item")
        }
        assertEquals<PhotoTile?>(PhotoTile.Empty(isRequired = true), item("room", ROOM_PHOTO, usesRoomPhoto = true).photoTile(listOf(kitchen[0])))
    }

    @Test
    fun `a failed read calls no tile empty, unless core reports the photo as missing`() {
        fun tile(item: CaptureItem, read: () -> List<StoredPhoto>?) = room("r").photoTile(item, readPhotos({ id, room -> assertEquals("i" to "r", id to room); read() }, "i", "r"))
        for (read in listOf<() -> List<StoredPhoto>?>({ null }, { error("disk") })) {
            assertEquals<PhotoTile?>(PhotoTile.Failed, tile(item("oven"), read))
            assertEquals<PhotoTile?>(PhotoTile.Empty(isRequired = true), tile(item("oven", PHOTO), read))
        }
        assertEquals<PhotoTile?>(PhotoTile.Filled(listOf(kitchen[2])), tile(item("sink")) { kitchen })
    }

    @Test
    fun `the photos of one bedroom give no tile in the other, also while its own read still runs`() {
        val wall = photo("1", "wall")
        val read = readPhotos({ _, _ -> listOf(wall) }, "i", "bedroom 1")
        assertEquals<PhotoTile?>(PhotoTile.Filled(listOf(wall)), room("bedroom 1").photoTile(item("wall"), read))
        val others = listOf(read, RoomPhotos("bedroom 1", emptyList()), RoomPhotos("bedroom 1", null), null)
        assertEquals(others.map { null }, others.map { room("bedroom 2").photoTile(item("wall", PHOTO), it) })
    }

    @Test
    fun `a photo says that it is one of the room, its source, its time and its mark`() {
        assertEquals("Camera · ${shownTime(7)}", photo("1", "oven").words)
        assertEquals("Room photo · Imported · Contains tenant belongings", photo("2", null, PhotoSource.IMPORTED, at = null, marked = true).words)
        assertEquals("Imported · ${shownTime(9)} · Contains tenant belongings", photo("3", "sink", PhotoSource.IMPORTED, at = 9, marked = true).words)
    }
}
