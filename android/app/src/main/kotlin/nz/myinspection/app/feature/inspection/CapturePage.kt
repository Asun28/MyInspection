package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** Something that the screen does only when no save is left, such as leaving. It is data and no callback, because a new activity can take the place of the one that asked. */
interface CaptureStep

/** The draft of one open capture page and its status saves. It reads the draft at once and holds no activity, and [scope] must outlive the page.
 * [read] gives null and [save] gives false when they fail; neither throws. */
class CapturePage(private val scope: CoroutineScope, private val read: suspend () -> CaptureDraft?, private val save: suspend (RoomSave) -> Boolean) {
    /** The draft as core last gave it. Null while [isBusy] is false means that the read failed. */
    var draft by mutableStateOf<CaptureDraft?>(null)
        private set
    val lastDraft: CaptureDraft? get() = null
    /** True while a read or a save runs. */
    var isBusy by mutableStateOf(false)
        private set
    /** The save that core did not confirm. */
    var failed by mutableStateOf<RoomSave?>(null)
        private set
    val step: CaptureStep? get() = null
    /** Changing the room and leaving wait for a running save and for the answer to a failed one. */
    val canLeave: Boolean get() = !isBusy && failed == null

    init { reread() }

    /** Reads the draft again. Does nothing while a read or a save runs. */
    fun reread() = update {}

    /** Stores [status] for an item of [draft] with the note that the item has there, because core replaces the note. */
    fun rate(roomId: String, stableId: String, status: String) {
        val shown = draft ?: return
        val item = shown.rooms.find { it.progress.roomInstanceId == roomId }?.items?.find { it.stableId == stableId } ?: return
        if (failed == null && status != item.status) store(RoomSave(shown.inspectionId, roomId, listOf(ItemAnswer(stableId, status, item.note))))
    }

    fun ask(next: CaptureStep) {}

    fun stepDone() {}

    fun retry() { failed?.let(::store) }
    /** Gives up the failed save. */
    fun keepRecorded() { failed = null }

    private fun store(command: RoomSave) = update { failed = command.takeUnless { save(it) } }

    /** Runs [write] and then reads the draft, also after a failed save: core decides the status and the gaps on the page. */
    private fun update(write: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        scope.launch { write(); draft = read(); isBusy = false }
    }
}

/** True only when core confirms [command]. Blocking. */
fun RoomSaver.stores(command: RoomSave): Boolean = try { save(command) == SaveOutcome.Saved } catch (e: Exception) { false }
