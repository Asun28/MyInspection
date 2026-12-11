package nz.myinspection.core.report.importing.commit

import nz.myinspection.core.db.MyInspectionDatabase

/** Why a commit refuses a plan whose live context changed after planning. */
enum class ImportLiveRejection {
    PROPERTY_INACTIVE, TENANCY_MISMATCH, TEMPLATE_NOT_CURRENT, SUPPRESSION_CHANGED, ROOM_PLAN_CHANGED, ACTIVE_DRAFT,
    SOURCE_ALREADY_IMPORTED,
}

internal fun recheckImportContext(db: MyInspectionDatabase, plan: ImportCommitPlan): ImportLiveRejection? = null
