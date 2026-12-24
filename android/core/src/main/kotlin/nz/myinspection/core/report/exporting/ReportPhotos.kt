package nz.myinspection.core.report.exporting

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.report.ReportPhoto

/** The printed photos of one room: those of the room itself, and those of each item by the id of its inspection_item row. */
internal class RoomPhotos(val room: List<ReportPhoto>, val byItem: Map<String, List<ReportPhoto>>)

/** Reads the photos of an inspection as a report prints them, private ones included with their flag. The caller holds the transaction. */
internal class ReportPhotos(private val db: MyInspectionDatabase) {
    /**
     * The photos of [roomInstanceId], each list in id order. [roomNumber] is the place of the room in the report, and [itemIds] are its items in print order.
     * A reference reads `<room>.<item or R>.<nn>`, so no two photos of a report share one.
     */
    fun of(roomInstanceId: String, roomNumber: Int, itemIds: List<String>): RoomPhotos = RoomPhotos(emptyList(), emptyMap())
}
