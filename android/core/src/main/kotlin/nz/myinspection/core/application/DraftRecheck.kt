package nz.myinspection.core.application

import nz.myinspection.core.db.MyInspectionDatabase

/** Why a save or finalize command refuses a draft at its transaction boundary. */
enum class DraftRejection { NOT_FOUND, FINALIZED, PROPERTY_INACTIVE, TENANCY_MISMATCH, ROOM_NOT_IN_INSPECTION }

/**
 * Rechecks that [inspectionId] is a draft, not discarded, on an active property, that its tenancy (if any) is active and on the same
 * property, and that [roomInstanceId] (if given) belongs to it. Only reads [db]; the caller runs it inside its own
 * transaction, so the result holds for the writes that follow there. Returns null when every check holds.
 */
internal fun recheckDraft(db: MyInspectionDatabase, inspectionId: String, roomInstanceId: String?): DraftRejection? {
    val inspection = db.inspectionQueries.selectById(inspectionId).executeAsOneOrNull()?.takeIf { it.deleted_at == null }
        ?: return DraftRejection.NOT_FOUND
    if (inspection.finalized_at != null) return DraftRejection.FINALIZED
    db.propertyQueries.selectActiveById(inspection.property_id).executeAsOneOrNull()
        ?: return DraftRejection.PROPERTY_INACTIVE
    if (inspection.tenancy_id != null) {
        val tenancy = db.tenancyQueries.selectActiveById(inspection.tenancy_id).executeAsOneOrNull()
        if (tenancy?.property_id != inspection.property_id) return DraftRejection.TENANCY_MISMATCH
    }
    if (roomInstanceId != null) {
        val room = db.roomInstanceQueries.selectById(roomInstanceId).executeAsOneOrNull()
        if (room?.inspection_id != inspectionId) return DraftRejection.ROOM_NOT_IN_INSPECTION
    }
    return null
}
