package nz.myinspection.core.history

import nz.myinspection.core.db.MyInspectionDatabase

/** How an earlier inspection relates to the current one. BASELINE wins when it is also the previous inspection. */
enum class EarlierRelation { PREVIOUS, BASELINE, NONE }

data class EarlierInspection(val inspectionId: String, val type: String, val scheduledAt: Long, val relation: EarlierRelation)

/** The earlier inspections that compare mode offers (context/DESIGN.md, Compare). */
class EarlierInspections(private val db: MyInspectionDatabase) {
    /**
     * The finalized, not deleted inspections of the property of [inspectionId] scheduled strictly before it,
     * newest first, of any type and any tenancy, each with its relation to [inspectionId].
     */
    fun of(inspectionId: String): List<EarlierInspection> {
        val current = checkNotNull(db.inspectionQueries.selectById(inspectionId).executeAsOneOrNull()) {
            "no such inspection: $inspectionId"
        }
        return db.inspectionQueries.selectFinalizedByProperty(current.property_id).executeAsList()
            .filter { it.scheduled_at < current.scheduled_at }
            .map { row ->
                val relation = when (row.id) {
                    current.baseline_inspection_id -> EarlierRelation.BASELINE
                    current.previous_inspection_id -> EarlierRelation.PREVIOUS
                    else -> EarlierRelation.NONE
                }
                EarlierInspection(row.id, row.type, row.scheduled_at, relation)
            }
    }
}
