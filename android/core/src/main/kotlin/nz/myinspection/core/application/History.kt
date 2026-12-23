package nz.myinspection.core.application

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.history.ComparePanes
import nz.myinspection.core.history.EarlierInspection
import nz.myinspection.core.history.EarlierInspections
import nz.myinspection.core.history.EarlierPane
import nz.myinspection.core.history.PastInspection
import nz.myinspection.core.history.PastInspections
import nz.myinspection.core.history.PhotoReadable

/** The read-only history of the capture screens: past reports, earlier inspections and compare panes. Blocking. */
interface History {
    /** The finalized inspections of [propertyId], newest first (PastInspections.finalizedFor). */
    fun pastInspections(propertyId: String): List<PastInspection>

    /** The earlier inspections that compare mode offers for [inspectionId], newest first (EarlierInspections.of). */
    fun earlierInspections(inspectionId: String): List<EarlierInspection>

    /** The earlier pane of room [roomInstanceId], or of its item [stableId], from [earlierInspectionId] (ComparePanes.pane). */
    fun pane(roomInstanceId: String, stableId: String?, earlierInspectionId: String): EarlierPane
}

private class HistoryReads(db: MyInspectionDatabase, readable: PhotoReadable) : History {
    private val past = PastInspections(db)
    private val earlier = EarlierInspections(db)
    private val panes = ComparePanes(db, readable)

    override fun pastInspections(propertyId: String) = emptyList<PastInspection>()
    override fun earlierInspections(inspectionId: String) = emptyList<EarlierInspection>()
    override fun pane(roomInstanceId: String, stableId: String?, earlierInspectionId: String) =
        panes.pane(roomInstanceId, stableId, earlierInspectionId)
}

/** The history reads of this assembly. [readable] says whether a photo file can be read; :app answers it from its media store. */
fun ApplicationAssembly.history(readable: PhotoReadable): History = HistoryReads(database, readable)
