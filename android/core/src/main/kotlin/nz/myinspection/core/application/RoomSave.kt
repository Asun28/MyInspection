package nz.myinspection.core.application

import nz.myinspection.core.capture.InspectionRepository

/** The answer to one check item of a room: its stable id, its status and an optional note. */
data class ItemAnswer(val stableId: String, val status: String, val note: String?)

/** Saves [answers] for room [roomInstanceId] of inspection [inspectionId]: at least one answer, one per stable id. */
data class RoomSave(val inspectionId: String, val roomInstanceId: String, val answers: List<ItemAnswer>) {
    init {
        require(answers.isNotEmpty()) { "a room save needs at least one answer" }
        require(answers.distinctBy { it.stableId }.size == answers.size) { "a room save has one answer per stable id" }
    }
}

/** Why a room save wrote nothing: a failed draft recheck, or an answer that fails the capture rules. */
sealed interface SaveRejection {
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

/**
 * Runs the draft recheck and then setItemStatus for every answer inside one transaction. Each setItemStatus
 * transaction joins that outer transaction, so a capture rule failure on any answer rolls back the whole save.
 */
internal class RoomSaveUseCase(private val assembly: ApplicationAssembly) : RoomSaver {
    private val db = assembly.database
    private val repository = InspectionRepository(db, assembly.ids, assembly.clock)

    override fun save(command: RoomSave): SaveOutcome {
        val write = try {
            assembly.gatedWrite { db.transactionWithResult<SaveOutcome> { saveInTransaction(command) } }
        } catch (e: IllegalArgumentException) {
            return SaveOutcome.Rejected(SaveRejection.InvalidAnswer)
        } catch (e: IllegalStateException) { // setItemStatus reports an unknown stable id this way
            return SaveOutcome.Rejected(SaveRejection.InvalidAnswer)
        }
        return when (write) {
            is GatedWrite.Done<SaveOutcome> -> write.value
            GatedWrite.Closed -> SaveOutcome.Unavailable
        }
    }

    private fun saveInTransaction(command: RoomSave): SaveOutcome {
        recheckDraft(db, command.inspectionId, command.roomInstanceId)?.let {
            return SaveOutcome.Rejected(SaveRejection.Draft(it))
        }
        for (answer in command.answers) {
            repository.setItemStatus(command.inspectionId, command.roomInstanceId, answer.stableId, answer.status, answer.note)
        }
        return SaveOutcome.Saved
    }
}

fun ApplicationAssembly.roomSaver(): RoomSaver = RoomSaveUseCase(this)
