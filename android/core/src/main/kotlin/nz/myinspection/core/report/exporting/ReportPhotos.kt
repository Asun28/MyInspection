package nz.myinspection.core.report.exporting

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Photo
import nz.myinspection.core.model.PhotoSnapshot
import nz.myinspection.core.report.ReportPhoto

/** The printed photos of one room: those of the room itself, and those of each item by the id of its inspection_item row. */
internal class RoomPhotos(val room: List<ReportPhoto>, val byItem: Map<String, List<ReportPhoto>>)

/** Reads the photos of an inspection as a report prints them, private ones included with their flag. The caller holds the transaction. */
internal class ReportPhotos(private val db: MyInspectionDatabase) {
    /**
     * The photos of [roomInstanceId], each list in id order. [roomNumber] is the place of the room in the report, and [itemIds] are its items in print order.
     * A reference reads `<room>.<item or R>.<nn>`, so no two photos of a report share one.
     */
    fun of(roomInstanceId: String, roomNumber: Int, itemIds: List<String>): RoomPhotos {
        val rows = db.photoQueries.selectByRoomInstance(roomInstanceId).executeAsList().sortedBy { it.id }
        return RoomPhotos(
            rows.filter { it.inspection_item_id == null }.numbered("$roomNumber.R"),
            itemIds.withIndex().associate { (i, id) -> id to rows.filter { it.inspection_item_id == id }.numbered("$roomNumber.${i + 1}") },
        )
    }

    private fun List<Photo>.numbered(slot: String) = mapIndexed { i, row ->
        val roomLevel = row.inspection_item_id == null && row.item_stable_id == null // as InspectionSnapshotAssembler has it
        ReportPhoto(row.id, PhotoSnapshot(row.content_hash, row.source, row.exif_time_ms, roomLevel), row.privacy_flag == 1L,
            "$slot." + "${i + 1}".padStart(2, '0'), row.created_at)
    }
}
