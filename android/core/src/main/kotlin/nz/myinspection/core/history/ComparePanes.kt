package nz.myinspection.core.history

import nz.myinspection.core.db.MyInspectionDatabase

/** The one outcome of an earlier compare pane (context/DESIGN.md, Compare mode, Outcomes). */
enum class PaneOutcome { READY, NO_MATCH, NO_PHOTO, ARCHIVED, FAILED }

/**
 * An earlier pane: its outcome and, except for NO_MATCH and NO_PHOTO, the one photo it names.
 * [hasTenantBelongings] is the mark of that photo (photo.privacy_flag): false when the photo is not marked, or when the pane names no photo.
 * False does not say that the photo shows no tenant belongings.
 */
data class EarlierPane(val outcome: PaneOutcome, val photoId: String?, val relPath: String?, val hasTenantBelongings: Boolean = false)

/** Port that `:app` answers from its media store; `:core` opens no file. */
fun interface PhotoReadable { fun isReadable(relPath: String): Boolean }

/** Pairs a current room or item with an earlier inspection and names the one photo of the earlier pane. */
class ComparePanes(private val db: MyInspectionDatabase, private val readable: PhotoReadable) {
    /**
     * The room pairs by room key and instance number. An item that is not ROOM_PANORAMA also pairs by [stableId]:
     * its photos name the stable id or the active item row. A room photo or a ROOM_PANORAMA item uses the room photos.
     * The pane names the first photo by creation time, then id.
     */
    fun pane(roomInstanceId: String, stableId: String?, earlierInspectionId: String): EarlierPane {
        val room = checkNotNull(db.roomInstanceQueries.selectById(roomInstanceId).executeAsOneOrNull()) {
            "no such room_instance: $roomInstanceId"
        }
        val earlierRoom = db.roomInstanceQueries.selectActiveByIdentity(earlierInspectionId, room.room_key, room.instance_no)
            .executeAsOneOrNull() ?: return EarlierPane(PaneOutcome.NO_MATCH, null, null)
        val photos = db.photoQueries.selectByRoomInstance(earlierRoom.id).executeAsList()
        val target = if (stableId == null || isPanorama(room.inspection_id, stableId)) {
            photos.filter { it.inspection_item_id == null && it.item_stable_id == null }
        } else {
            val item = db.inspectionItemQueries.selectActiveByRoomAndStableId(earlierInspectionId, earlierRoom.id, stableId)
                .executeAsOneOrNull()
            val own = photos.filter { it.item_stable_id == stableId || (item != null && it.inspection_item_id == item.id) }
            if (item == null && own.isEmpty()) return EarlierPane(PaneOutcome.NO_MATCH, null, null)
            own
        }
        val photo = target.minWithOrNull(compareBy({ it.created_at }, { it.id }))
            ?: return EarlierPane(PaneOutcome.NO_PHOTO, null, null)
        val state = db.mediaArchiveQueries.selectLocalAssetStateByPath(photo.rel_path).executeAsOneOrNull()?.state
        val outcome = when {
            state == "ARCHIVED" || state == "RESTORING" -> PaneOutcome.ARCHIVED
            runCatching { readable.isReadable(photo.rel_path) }.getOrDefault(false) -> PaneOutcome.READY
            else -> PaneOutcome.FAILED
        }
        return EarlierPane(outcome, photo.id, photo.rel_path, hasTenantBelongings = photo.privacy_flag == 1L)
    }

    /** ROOM_PANORAMA is read from the template version of the current inspection. */
    private fun isPanorama(inspectionId: String, stableId: String): Boolean {
        val inspection = db.inspectionQueries.selectById(inspectionId).executeAsOne()
        return db.checkItemDefQueries.selectActiveByTemplateVersionAndStableId(inspection.template_version_id, stableId)
            .executeAsOneOrNull()?.photo_rule == "ROOM_PANORAMA"
    }
}
