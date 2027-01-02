package nz.myinspection.core.application

import nz.myinspection.core.media.PhotoSource

/**
 * A stored photo of the item [stableId], or of its room when that is null. [takenAtMs] is null when the photo does not tell its time.
 * [hasTenantBelongings] is the mark of the photo (photo.privacy_flag). False means not marked, and it does not say that the photo shows none.
 */
data class StoredPhoto(val id: String, val stableId: String?, val relPath: String, val source: PhotoSource, val takenAtMs: Long?, val hasTenantBelongings: Boolean)

/** The stored photos of a room for the capture page. Blocking: call it off the main thread. */
fun interface RoomPhotoReads {
    /**
     * The photos of room [roomInstanceId] of the draft [inspectionId] by creation time, then id, as ComparePanes orders them. A replaced or removed photo is not in the list.
     * Core opens no file, so a photo whose file is gone is in the list.
     * An empty list: the room has no photo. Null, which does not say that: when the draft recheck of a room save refuses the inspection or the room.
     */
    fun of(inspectionId: String, roomInstanceId: String): List<StoredPhoto>?
}

/** The photo reads of this assembly. */
fun ApplicationAssembly.roomPhotoReads(): RoomPhotoReads {
    val db = database
    return RoomPhotoReads { inspectionId, roomInstanceId -> db.transactionWithResult {
        if (recheckDraft(db, inspectionId, roomInstanceId) != null) return@transactionWithResult null
        db.photoQueries.selectByRoomInstance(roomInstanceId).executeAsList().sortedWith(compareBy({ it.created_at }, { it.id })).map { photo ->
            // A photo of an imported report names only the row of its item.
            val item = photo.item_stable_id ?: photo.inspection_item_id?.let { db.inspectionItemQueries.selectById(it).executeAsOne().stable_id }
            StoredPhoto(photo.id, item, photo.rel_path, PhotoSource.valueOf(photo.source), photo.exif_time_ms, photo.privacy_flag == 1L)
        }
    } }
}
