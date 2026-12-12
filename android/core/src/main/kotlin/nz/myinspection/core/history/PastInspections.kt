package nz.myinspection.core.history

import nz.myinspection.core.db.MyInspectionDatabase

/** One finalized inspection of a property, as the dated list of past reports shows it. */
data class PastInspection(val inspectionId: String, val type: String, val scheduledAt: Long, val finalizedAt: Long)

/** RED stub: the API exists, the query does not yet. */
class PastInspections(@Suppress("unused") private val db: MyInspectionDatabase) {
    fun finalizedFor(@Suppress("UNUSED_PARAMETER") propertyId: String): List<PastInspection> = emptyList()
}
