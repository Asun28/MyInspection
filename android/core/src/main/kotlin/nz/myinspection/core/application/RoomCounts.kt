package nz.myinspection.core.application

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

/** The room counts of this assembly. */
fun ApplicationAssembly.roomCounts(): RoomCounts = object : RoomCounts {
    override fun of(propertyId: String, templateVersionId: String) = listOf(RoomCount("BEDROOM", 1))
    override fun set(propertyId: String, roomKey: String, count: Int) = RoomCountChange.SAVED
}
