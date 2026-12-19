package nz.myinspection.core.application

import kotlinx.serialization.json.Json
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.media.PhotoTarget

/** The OK status of inspection [type]: NO_ISSUE for ANNUAL, GOOD for every other type. */
fun okStatus(type: String): String = if (type == "ANNUAL") "NO_ISSUE" else "GOOD"

/**
 * Saves one photo run photo in one transaction: with [rateOk] on, it first rates an unrated item that allows the OK
 * status, then runs the record step. A result other than Recorded, or an exception, rolls back the rating.
 */
class PhotoRunSave(private val db: MyInspectionDatabase, private val repository: InspectionRepository) {
    fun save(
        inspectionId: String,
        roomInstanceId: String,
        stableId: String,
        rateOk: Boolean,
        record: (PhotoTarget) -> PhotoAssociationResult,
    ): PhotoAssociationResult = db.transactionWithResult {
        if (rateOk) rateOkIfUnrated(inspectionId, roomInstanceId, stableId)
        val result = record(PhotoTarget(roomInstanceId, itemStableId = stableId))
        if (result !is PhotoAssociationResult.Recorded) rollback(result)
        result
    }

    private fun rateOkIfUnrated(inspectionId: String, roomInstanceId: String, stableId: String) {
        if (db.inspectionItemQueries.selectActiveByRoomAndStableId(inspectionId, roomInstanceId, stableId).executeAsOneOrNull() != null) return
        val inspection = db.inspectionQueries.selectById(inspectionId).executeAsOne()
        val def = db.checkItemDefQueries.selectByTemplateVersion(inspection.template_version_id).executeAsList().first { it.stable_id == stableId }
        val ok = okStatus(inspection.type)
        if (ok in Json.decodeFromString<List<String>>(def.allowed_statuses)) repository.setItemStatus(inspectionId, roomInstanceId, stableId, ok, null)
    }
}
