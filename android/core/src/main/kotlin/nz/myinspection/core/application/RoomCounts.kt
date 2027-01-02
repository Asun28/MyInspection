package nz.myinspection.core.application

import nz.myinspection.core.capture.InspectionRepository

/** A room that a property can have more than once, and how many of it the next inspection gets. */
data class RoomCount(val roomKey: String, val count: Int)

/** ACTIVE_DRAFT: the property holds a draft, which keeps its rooms. UNDO_OPEN: Undo can still restore a discarded one, for at most 6 s. UNAVAILABLE: the assembly is retired or asks for a restore.
 *  Only SAVED wrote something. */
enum class RoomCountChange { SAVED, ACTIVE_DRAFT, UNDO_OPEN, UNAVAILABLE }

/** How many of each repeatable room a property has, such as its bedrooms. Blocking: call it off the main thread. */
interface RoomCounts {
    /** The repeatable rooms of [templateVersionId] in template order, 1 for a room without a stored count. A missing property or template throws. */
    fun of(propertyId: String, templateVersionId: String): List<RoomCount>

    /** Stores [count], 1 to 99, for the later inspections of the property. Another count, a missing property or a room that no template repeats throws, unless the change is refused for a reason of [RoomCountChange]. */
    fun set(propertyId: String, roomKey: String, count: Int): RoomCountChange
}

private class RoomCountsCommand(private val assembly: ApplicationAssembly) : RoomCounts {
    private val db = assembly.database

    override fun of(propertyId: String, templateVersionId: String): List<RoomCount> = db.transactionWithResult {
        db.propertyQueries.selectActiveById(propertyId).executeAsOne()
        db.templateVersionQueries.selectActiveById(templateVersionId).executeAsOne()
        val stored = db.propertyRoomConfigQueries.selectActiveByProperty(propertyId).executeAsList().associate { it.room_key to it.instance_count.toInt() }
        db.templateRoomDefQueries.selectByTemplateVersionIncludingDeleted(templateVersionId).executeAsList()
            .filter { it.repeatable == 1L && it.deleted_at == null }.map { RoomCount(it.room_key, stored[it.room_key] ?: 1) }
    }

    override fun set(propertyId: String, roomKey: String, count: Int): RoomCountChange = (assembly.gatedWrite {
        assembly.draftDiscard.changeRooms(propertyId) {
            if (db.inspectionQueries.selectDraftByProperty(propertyId).executeAsList().isNotEmpty()) return@changeRooms RoomCountChange.ACTIVE_DRAFT
            InspectionRepository(db, assembly.ids, assembly.clock).setRepeatableRoomCount(propertyId, roomKey, count)
            RoomCountChange.SAVED
        } ?: RoomCountChange.UNDO_OPEN
    } as? GatedWrite.Done)?.value ?: RoomCountChange.UNAVAILABLE
}

/** The room counts of this assembly. */
fun ApplicationAssembly.roomCounts(): RoomCounts = RoomCountsCommand(this)
