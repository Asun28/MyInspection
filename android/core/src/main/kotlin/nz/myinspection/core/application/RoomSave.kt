package nz.myinspection.core.application

/** The answer to one check item of a room: its stable id, its status and an optional note. */
data class ItemAnswer(val stableId: String, val status: String, val note: String?)

/** Saves [answers] for room [roomInstanceId] of inspection [inspectionId]: at least one answer, one per stable id. */
data class RoomSave(val inspectionId: String, val roomInstanceId: String, val answers: List<ItemAnswer>) {
    init {
        require(answers.isNotEmpty()) { "a room save needs at least one answer" }
        require(answers.distinctBy { it.stableId }.size == answers.size) { "a room save has one answer per stable id" }
    }
}

/** Why a room save wrote nothing. */
sealed interface SaveRejection {
    /** The draft recheck failed with [reason]. */
    data class Draft(val reason: DraftRejection) : SaveRejection

    /** An answer failed the capture rules of InspectionRepository.setItemStatus. */
    data object InvalidAnswer : SaveRejection
}

sealed interface SaveOutcome {
    data object Saved : SaveOutcome
    data class Rejected(val reason: SaveRejection) : SaveOutcome

    /** The assembly is retired; nothing was written. */
    data object Unavailable : SaveOutcome
}

/** Saves all answers of one room, or none. Blocking: call it off the main thread. */
fun interface RoomSaver {
    fun save(command: RoomSave): SaveOutcome
}

internal class RoomSaveUseCase(private val assembly: ApplicationAssembly) : RoomSaver {
    override fun save(command: RoomSave): SaveOutcome = SaveOutcome.Saved // RED stub
}

fun ApplicationAssembly.roomSaver(): RoomSaver = RoomSaveUseCase(this)
