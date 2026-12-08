package nz.myinspection.core.application

import nz.myinspection.core.db.MyInspectionDatabase

/** Why a save or finalize command refuses a draft at its transaction boundary. */
enum class DraftRejection { NOT_FOUND, FINALIZED, PROPERTY_INACTIVE, TENANCY_MISMATCH, ROOM_NOT_IN_INSPECTION }

internal fun recheckDraft(db: MyInspectionDatabase, inspectionId: String, roomInstanceId: String?): DraftRejection? = null
