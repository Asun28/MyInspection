package nz.myinspection.core.report.exporting

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.model.InspectionItemSnapshot
import nz.myinspection.core.report.ReportItem
import nz.myinspection.core.report.ReportRoom
import nz.myinspection.core.report.ReportText

/** Reads the rooms and items of an inspection as a report prints them. The caller holds the transaction. */
internal class ReportRooms(private val db: MyInspectionDatabase) {
    /**
     * The rooms of [inspectionId] in the order of its template version [templateId], then by number.
     * A room that the template does not declare comes after the declared ones, by its first item, as planRoomInstances has it.
     * A room without an item and a photo is left out. A deleted definition still counts, and an active one of the same key wins.
     */
    fun of(inspectionId: String, templateId: String): List<ReportRoom> {
        val definitions = db.checkItemDefQueries.selectByTemplateVersionIncludingDeleted(templateId).executeAsList()
            .sortedBy { it.deleted_at == null }.associateBy { it.stable_id }
        val declared = db.templateRoomDefQueries.selectByTemplateVersionIncludingDeleted(templateId).executeAsList()
            .sortedBy { it.deleted_at == null }.associateBy { it.room_key }
        val rows = db.roomInstanceQueries.selectByInspection(inspectionId).executeAsList()
        val keys = declared.values.sortedBy { it.sort }.map { it.room_key } +
            definitions.values.sortedBy { it.sort }.map { it.room } + rows.map { it.room_key }.sorted()
        // The query puts an item with a deleted definition first, so the definitions set the order here.
        val items = db.inspectionItemQueries.selectByInspectionInTemplateOrder(inspectionId).executeAsList()
            .sortedBy { definitions.getValue(it.stable_id).sort }.groupBy { it.room_instance_id }
        return rows.sortedWith(compareBy({ keys.indexOf(it.room_key) }, { it.instance_no })).mapIndexed { index, room ->
            val number = room.instance_no.takeIf { rows.count { it.room_key == room.room_key } > 1 }
            val own = items[room.id].orEmpty()
            val photos = ReportPhotos(db).of(room.id, index + 1, own.map { it.id })
            val printed = own.map { item ->
                val label = definitions.getValue(item.stable_id).let { ReportText(it.text_en, mapOf("zh" to it.text_zh).filterValues(String::isNotBlank)) }
                ReportItem(item.id, InspectionItemSnapshot(item.stable_id, item.status, item.note, item.wear_or_damage), label, photos.byItem.getValue(item.id))
            }
            ReportRoom(room.id, ReportWording.room(room.room_key, number), printed, photos.room)
        }.filter { it.items.isNotEmpty() || it.photos.isNotEmpty() }
    }
}
