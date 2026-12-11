package nz.myinspection.core.report.importing.commit

import nz.myinspection.core.capture.planRoomInstances
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.report.importing.plan.ImportRoomInstance
import nz.myinspection.core.template.TemplateStore

/** Why a commit refuses a plan whose live context changed after planning. */
enum class ImportLiveRejection { PROPERTY_INACTIVE, TENANCY_MISMATCH, TEMPLATE_NOT_CURRENT, SUPPRESSION_CHANGED, ROOM_PLAN_CHANGED, ACTIVE_DRAFT, SOURCE_ALREADY_IMPORTED }

/**
 * Rechecks the planning snapshot of [plan] against the live database. Only reads [db]; the caller runs it inside its
 * own transaction, so the result holds for the writes that follow there. Returns null when every live fact matches.
 */
internal fun recheckImportContext(db: MyInspectionDatabase, plan: ImportCommitPlan): ImportLiveRejection? {
    db.propertyQueries.selectActiveById(plan.propertyId).executeAsOneOrNull() ?: return ImportLiveRejection.PROPERTY_INACTIVE
    val tenancyPropertyId = db.tenancyQueries.selectActiveById(plan.tenancyId).executeAsOneOrNull()?.property_id
    if (tenancyPropertyId != plan.propertyId) return ImportLiveRejection.TENANCY_MISMATCH
    val templateId = TemplateStore(db).currentRoutineVersionId()
    val hash = templateId?.let { db.templateVersionQueries.selectActiveById(it).executeAsOneOrNull()?.content_hash }
    if (templateId != plan.templateVersionId || hash != plan.templateContentHash) return ImportLiveRejection.TEMPLATE_NOT_CURRENT
    val suppressed = db.propertyItemOverrideQueries.selectByProperty(plan.propertyId).executeAsList()
        .filter { it.suppressed == 1L }.mapTo(mutableSetOf()) { it.stable_id }
    if (suppressed != plan.suppressedStableIds) return ImportLiveRejection.SUPPRESSION_CHANGED
    val rooms = db.planRoomInstances(plan.propertyId, plan.templateVersionId, suppressed)
        .map { ImportRoomInstance(it.roomKey, it.instanceNo, it.displayLabel) }
    if (rooms != plan.rooms) return ImportLiveRejection.ROOM_PLAN_CHANGED
    if (db.inspectionQueries.selectDraftByProperty(plan.propertyId).executeAsList().isNotEmpty()) return ImportLiveRejection.ACTIVE_DRAFT
    val receipt = db.reportInterchangeQueries.selectImportReceiptBySource(plan.sourceSha256).executeAsOneOrNull()
    return ImportLiveRejection.SOURCE_ALREADY_IMPORTED.takeIf { receipt != null }
}
