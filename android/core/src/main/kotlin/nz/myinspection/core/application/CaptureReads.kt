package nz.myinspection.core.application

import nz.myinspection.core.capture.*

/** One item of a room: its English text, its stored answer, and the evidence that core still needs for it. [usesRoomPhoto] says that the photo of the item is the room photo, also when the room has one. */
data class CaptureItem(val stableId: String, val text: String, val allowedStatuses: List<String>, val status: String?, val note: String?,
                       val gaps: List<EvidenceGap>, val usesRoomPhoto: Boolean = false)

/** One room of a draft with its items in template order. */
data class CaptureRoom(val progress: RoomProgress, val items: List<CaptureItem>)

/** A draft inspection with its rooms in walk order. */
data class CaptureDraft(val inspectionId: String, val propertyId: String, val type: String, val scheduledAt: Long,
                        val photoPolicy: ItemPhotoPolicy, val rooms: List<CaptureRoom>)

/** The read of the capture page. Blocking: call it off the main thread. */
fun interface CaptureReads {
    /** The draft [inspectionId] from one database state, or null when the draft recheck of a room save refuses it. */
    fun draft(inspectionId: String): CaptureDraft?
}

/** The capture reads of this assembly. */
fun ApplicationAssembly.captureReads(): CaptureReads {
    val db = database
    val repository = InspectionRepository(db, ids, clock)
    return CaptureReads { id ->
        db.transactionWithResult {
            if (recheckDraft(db, id, roomInstanceId = null) != null) return@transactionWithResult null
            val inspection = db.inspectionQueries.selectById(id).executeAsOne()
            val policy = storedPhotoPolicy(db, id)
            val rooms = repository.loadRoomSnapshots(inspection)
            val gaps = computeMissingEvidence(inspection.type, rooms, policy).targets.associate { (it.roomInstanceId to it.stableId) to it.gaps }
            val texts = db.checkItemDefQueries.selectByTemplateVersion(inspection.template_version_id).executeAsList()
                .associate { it.stable_id to it.text_en }
            CaptureDraft(id, inspection.property_id, inspection.type, inspection.scheduled_at, policy, rooms.map { room ->
                CaptureRoom(computeRoomProgress(inspection.type, room, policy), room.items.map { item ->
                    val answer = room.recordedItems[item.stableId]
                    CaptureItem(item.stableId, texts.getValue(item.stableId), item.allowedStatuses, answer?.status, answer?.note,
                        gaps[room.roomInstanceId to item.stableId].orEmpty(), item.photoRule == PHOTO_RULE_ROOM_PANORAMA)
                })
            })
        }
    }
}
