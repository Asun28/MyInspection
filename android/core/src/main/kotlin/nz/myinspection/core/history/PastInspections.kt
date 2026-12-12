package nz.myinspection.core.history

import nz.myinspection.core.db.MyInspectionDatabase
import java.util.Collections

/** One finalized inspection of a property, as the dated list of past reports shows it. */
data class PastInspection(val inspectionId: String, val type: String, val scheduledAt: Long, val finalizedAt: Long)

/** Lists the finalized, not deleted inspections of one property: newest scheduled_at first, ties by id descending. */
class PastInspections(private val db: MyInspectionDatabase) {
    fun finalizedFor(propertyId: String): List<PastInspection> {
        val entries = db.inspectionQueries.selectFinalizedByProperty(propertyId).executeAsList().map { row ->
            PastInspection(
                inspectionId = row.id,
                type = row.type,
                scheduledAt = row.scheduled_at,
                finalizedAt = checkNotNull(row.finalized_at) { "FINALIZED inspection ${row.id} has no finalized_at" },
            )
        }
        return Collections.unmodifiableList(entries)
    }
}
