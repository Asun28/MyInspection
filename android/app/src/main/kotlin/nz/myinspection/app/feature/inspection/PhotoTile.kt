package nz.myinspection.app.feature.inspection

import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.EvidenceGap
import nz.myinspection.core.media.PhotoSource

/** What the photo tile of one item shows (context/DESIGN.md, photo-evidence-tile). */
sealed interface PhotoTile {
    /** The stored photos of the item, or of its room for an item that uses the room photo, in the order of core. There is at least one. */
    data class Filled(val photos: List<StoredPhoto>) : PhotoTile
    /** The item has no photo. [isRequired] is true only where core reports that one is missing. */
    data class Empty(val isRequired: Boolean) : PhotoTile
    /** Nobody knows whether the item has a photo, because the photos of the room could not be read. */
    data object Failed : PhotoTile
}

/** One read of the stored photos of the room [roomId]. [photos] is null when the read failed and when core refused the room. */
data class RoomPhotos(val roomId: String, val photos: List<StoredPhoto>?)

/** Reads the photos of the room [roomId] of the draft [id]. Blocking: call it off the main thread. */
fun readPhotos(reads: RoomPhotoReads, id: String, roomId: String): RoomPhotos = RoomPhotos(roomId, try { reads.of(id, roomId) } catch (e: Exception) { null })

/** The tile of [item] of this room. Null while [read] is missing or belongs to another room, because two bedrooms have items with the same ids. */
fun CaptureRoom.photoTile(item: CaptureItem, read: RoomPhotos?): PhotoTile? {
    if (read?.roomId != progress.roomInstanceId) return null
    val own = read.photos.orEmpty().filter { it.stableId == if (item.usesRoomPhoto) null else item.stableId }
    val isMissing = EvidenceGap.PHOTO in item.gaps || EvidenceGap.ROOM_PHOTO in item.gaps
    return if (own.isNotEmpty()) PhotoTile.Filled(own) else if (read.photos == null && !isMissing) PhotoTile.Failed else PhotoTile.Empty(isMissing)
}

/** What a tile says about this photo: that it is one of the room, its source, the time that it tells, and its mark. */
val StoredPhoto.words: String get() = listOfNotNull("Room photo".takeIf { stableId == null }, if (source == PhotoSource.CAMERA) "Camera" else "Imported",
    takenAtMs?.let(::shownTime), "Contains tenant belongings".takeIf { hasTenantBelongings }).joinToString(" · ")
