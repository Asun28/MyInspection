package nz.myinspection.core.report.importing.commit

import java.time.LocalDate
import java.time.ZoneId
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.PHOTO_RULE_ROOM_PANORAMA
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.report.importing.plan.ImportTarget

/** Preallocated ids of one commit attempt: photoIds[i] names plan.photos[i], so the staged files and the rows agree. */
internal data class ImportDraftIds(val inspectionId: String, val photoIds: List<String>)

internal class ImportLiveRejected(val code: ImportLiveRejection) : IllegalStateException(code.name)

/** Writes a reviewed plan as one ordinary ROUTINE DRAFT with its rated items, imported photo rows and receipt, or writes nothing. */
internal class ImportDraftWriter(
    private val db: MyInspectionDatabase, uuid: Uuid7Generator = Uuid7Generator(), private val clock: ClockMs = SystemClockMs,
    private val beforeReceipt: () -> Unit = {},
) {
    private val repository = InspectionRepository(db, uuid, clock)

    fun write(plan: ImportCommitPlan, ids: ImportDraftIds) {
        require(ids.photoIds.size == plan.photos.size) { "one photo id per plan photo" }
        val scheduledAt = LocalDate.parse(plan.reportDate).atTime(12, 0).atZone(ZoneId.of("Pacific/Auckland")).toInstant().toEpochMilli()
        // createInspection and setItemStatus join this transaction; a failure in any step rolls every row back.
        db.transaction {
            recheckImportContext(db, plan)?.let { throw ImportLiveRejected(it) }
            val created = repository.createInspection("ROUTINE", plan.propertyId, plan.tenancyId, plan.templateVersionId, scheduledAt, ids.inspectionId)
            // The recheck proved that the live room plan equals plan.rooms, in order, so the created ids pair with it.
            val roomIds = plan.rooms.zip(created.roomInstanceIds).associate { (room, id) -> (room.roomKey to room.instanceNo) to id }
            fun roomId(target: ImportTarget) = roomIds.getValue(target.roomKey to target.instanceNo)
            plan.items.forEach { item ->
                repository.setItemStatus(ids.inspectionId, roomId(item.target), item.target.stableId, item.status, item.note)
            }
            val itemIds = db.inspectionItemQueries.selectByInspection(ids.inspectionId).executeAsList()
                .associate { (it.room_instance_id to it.stable_id) to it.id }
            // A ROOM_PANORAMA item has no item photo: its photo is the room photo (computeMissingPhotos, ComparePanes).
            val panoramas = db.checkItemDefQueries.selectByTemplateVersion(plan.templateVersionId).executeAsList()
                .filter { it.photo_rule == PHOTO_RULE_ROOM_PANORAMA }.mapTo(mutableSetOf()) { it.stable_id }
            val now = clock.nowMs()
            plan.photos.zip(ids.photoIds).forEach { (photo, photoId) ->
                val roomInstanceId = roomId(photo.target)
                val itemId = itemIds.getValue(roomInstanceId to photo.target.stableId) // the plan holds photos on rated targets only
                    .takeUnless { photo.target.stableId in panoramas }
                val affected = db.photoQueries.insert(photoId, itemId, roomInstanceId, MediaPaths.photoRelPath(plan.propertyId, ids.inspectionId, photoId),
                    photo.sourceSha256, null, "IMPORTED", photo.privacyFlag, now, now).value
                check(affected == 1L) { "photo insert affected $affected rows for $photoId" }
            }
            beforeReceipt()
            // Last, so the receipt triggers decide a duplicate source inside this transaction.
            db.reportInterchangeQueries.insertImportReceipt(ids.inspectionId, plan.sourceSha256, plan.sourceByteSize, plan.extractorVersion,
                plan.manifestSha256, plan.reportDate, plan.receipt.canonicalJson, plan.receipt.sha256, now)
        }
    }
}
