package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** Something that the screen does only when no save is left, such as leaving. It is data and no callback, because a new activity can take the place of the one that asked. */
interface CaptureStep
/** Opens the note of a rated item. Core stores no note without a status. */
data class OpenNote(val roomId: String, val stableId: String) : CaptureStep

/** The open note of one item. [stored] is the answer that core last confirmed, so a lost draft cannot hide typed text. */
data class NoteEdit(val roomId: String, val stored: ItemAnswer, val text: String)

/** The draft of one open capture page and its status saves. It reads the draft at once and holds no activity, and [scope] must outlive the page.
 * [read] gives null and [save] gives false when they fail; neither throws. */
class CapturePage(private val scope: CoroutineScope, private val read: suspend () -> CaptureDraft?, private val save: suspend (RoomSave) -> Boolean) {
    /** The draft as core last gave it. Null while [isBusy] is false means that the read failed. */
    var draft by mutableStateOf<CaptureDraft?>(null)
        private set
    /** True while a read or a save runs. */
    var isBusy by mutableStateOf(false)
        private set
    /** The save that core did not confirm. */
    var failed by mutableStateOf<RoomSave?>(null)
        private set
    private var lastRead: CaptureDraft? = null
    private var draftOfSave: CaptureDraft? = null
    /** The last draft that could be read, and during a failed save the draft of that save. It names the item and the room of [failed]. */
    val lastDraft: CaptureDraft? get() = if (failed == null) lastRead else draftOfSave
    /** The one open note. */
    val note: NoteEdit? = null
    /** True when [failed] is a save of [note]. */
    val isNoteFailed: Boolean = false
    private var asked by mutableStateOf<CaptureStep?>(null)
    /** The step that the screen can do now. It goes when a save starts and comes back after it, so the screen reads it at the moment that it does the step. */
    val step: CaptureStep? get() = asked.takeIf { canLeave }
    /** Changing the room and leaving wait for a running save and for the answer to a failed one. */
    val canLeave: Boolean get() = !isBusy && failed == null

    init { reread() }

    /** Reads the draft again. Does nothing while a read or a save runs. */
    fun reread() = update {}

    /** Stores [status] for an item of [draft] with the note that the item has there, because core replaces the note. */
    fun rate(roomId: String, stableId: String, status: String) {
        val shown = draft ?: return
        val item = shown.rooms.find { it.progress.roomInstanceId == roomId }?.items?.find { it.stableId == stableId } ?: return
        if (failed == null && status != item.status) store(RoomSave(shown.inspectionId, roomId, listOf(ItemAnswer(stableId, status, item.note))), shown)
    }

    /** Replaces the text of [note]. */
    fun type(text: String) { note?.copy(text = text) }

    /** Gives [next] to the screen, at once or after the running save. While a failed save has no answer, no new step is taken. */
    fun ask(next: CaptureStep) { if (failed == null) asked = next }

    /** The screen has done [step]. A step that still waits stays. */
    fun stepDone() { if (step != null) asked = null }

    /** Stores the failed save again. A step that waits for it stays. */
    fun retry() { failed?.let { store(it, draftOfSave) } }

    /** Gives up the failed save. A step that waits for it can then be done. */
    fun keepRecorded() { failed = null }

    private fun store(command: RoomSave, shown: CaptureDraft?) = update { draftOfSave = shown; failed = command.takeUnless { save(it) } }

    /** Runs [write] and then reads the draft, also after a failed save: core decides the status and the gaps on the page. */
    private fun update(write: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        scope.launch { write(); draft = read(); lastRead = draft ?: lastRead; isBusy = false }
    }
}

/** True only when core confirms [command]. Blocking. */
fun RoomSaver.stores(command: RoomSave): Boolean = try { save(command) == SaveOutcome.Saved } catch (e: Exception) { false }
