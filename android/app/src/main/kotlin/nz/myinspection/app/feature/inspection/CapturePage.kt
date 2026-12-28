package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** Something that the screen does only when no save is left, such as leaving. It is data and no callback, because a new activity can take the place of the one that asked. */
interface CaptureStep
/** Opens the note of a rated item. Core stores no note without a status. */
data class OpenNote(val roomId: String, val stableId: String) : CaptureStep

/** Stores the typed text and does nothing else, not even a new read of the draft. A step that waits keeps its place. */
data object KeepNote : CaptureStep

/** The open note of one item. [stored] is the answer that core last confirmed, so a lost draft cannot hide typed text. [undo] is the text before the last phrase. */
data class NoteEdit(val roomId: String, val stored: ItemAnswer, val text: String, val undo: String? = null) {
    /** The room and the item. */
    val place: Pair<String, String> get() = roomId to stored.stableId
    /** The answer with [text]. New text loses its outer spaces, and a blank note is stored as none, because core counts it as missing. */
    val typed: ItemAnswer get() = if (text == stored.note.orEmpty()) stored else stored.copy(note = text.trim().ifEmpty { null })
}

/** The draft of one open capture page, its status saves and its open note. It reads the draft at once and holds no activity, and [scope] must outlive the page.
 * [read] gives null, [save] gives false and [savePhoto] gives a problem when they fail; none throws. After each [pause] in the typing, and [longest] after the first unsaved change also without a pause, the page stores the note. [undoTime] ends the undo of a phrase. */
class CapturePage(private val scope: CoroutineScope, private val read: suspend () -> CaptureDraft?, private val save: suspend (RoomSave) -> Boolean, private val longest: suspend () -> Unit = { delay(10_000) }, private val pause: suspend () -> Unit = { delay(2_000) }, private val undoTime: suspend () -> Unit = { delay(6_000) }, private val savePhoto: suspend (PhotoPick) -> PhotoProblem? = { PhotoProblem.NOT_STORED }) {
    /** The draft as core last gave it. Null while [isBusy] is false means that the read failed. */
    var draft by mutableStateOf<CaptureDraft?>(null)
        private set
    /** True while a read or a save runs. */
    var isBusy by mutableStateOf(false)
        private set
    /** True while core stores an answer or a photo, and not while the page only reads. */
    var isSaving by mutableStateOf(false)
        private set
    /** The save that core did not confirm. */
    var failed by mutableStateOf<RoomSave?>(null)
        private set
    /** The chosen photo that core did not take, until a second try stores it or the user gives it up. */
    var failedPhoto by mutableStateOf<Pair<PhotoPick, PhotoProblem>?>(null)
        private set
    /** A chosen photo that waits for the running save or read. The screen asks for one photo at a time. */
    private var chosenPhoto by mutableStateOf<PhotoPick?>(null)
    private var lastRead: CaptureDraft? = null
    private var draftOfSave: CaptureDraft? = null
    /** The last draft that could be read, and during a failed save the draft of that save. It names the item and the room of [failed]. */
    val lastDraft: CaptureDraft? get() = if (failed == null) lastRead else draftOfSave
    /** The one open note. Its text stays until core confirms it or the user gives it up. */
    var note by mutableStateOf<NoteEdit?>(null)
        private set
    /** True when the last save was one of [note] and not of a rating. */
    private var isNoteSave = false
    /** True when [failed] is a save of [note], which still holds the text. */
    val isNoteFailed: Boolean get() = failed != null && isNoteSave
    /** True while a step other than [KeepNote] waits. */
    val isStepAsked: Boolean get() = asked != null && asked != KeepNote
    /** The room and the item of each failed save with an unclear result, until a read shows the status of the item: core can hold the old answer or the new one. */
    private var unsure by mutableStateOf(emptySet<Pair<String, String>>())
    /** False while an answer is on its way to core, while typed text, a photo or a failed save waits, or while nobody knows what core holds for the open note. */
    val isStored: Boolean get() = !isSaving && failed == null && failedPhoto == null && chosenPhoto == null && note.let { it == null || it.place !in unsure && it.typed == it.stored }
    private var typing: Job? = null
    private var isPauseOver = false // a pause ended during a read or a save, so the text goes to core after it, unless the user types on
    private var limit: Job? = null
    private var undoing: Job? = null
    /** True when core has a newer note than [draft]. Each step but [KeepNote] then reads the draft first. */
    private var isBehind = false
    private var asked by mutableStateOf<CaptureStep?>(null)
    /** The step that the screen can do now. It goes when a save starts or the user types, and comes back when all is stored, so the screen reads it at the moment that it does the step. */
    val step: CaptureStep? get() = asked.takeIf { canLeave }
    /** Changing the room and leaving wait for a running save and for the answer to a failed save or photo. */
    val canLeave: Boolean get() = !isBusy && failed == null && failedPhoto == null

    init { reread() }

    /** Reads the draft again. Does nothing while a read or a save runs. */
    fun reread() = update { isBehind = false }

    /** Stores [status] for an item of [draft] with the note that the item has there, because core replaces the note. While core can hold another one, it only reads the draft again.
     * True when core gets the status from this call or already has it, and false for each rating during a save or a read. */
    fun rate(roomId: String, stableId: String, status: String): Boolean {
        if ((roomId to stableId) in unsure) { reread(); return false }
        val item = item(roomId, stableId)
        if (item == null || isBusy || failed != null && status != item.status) return false
        val open = note?.takeIf { isBehind && it.place == roomId to stableId }
        if (status != item.status) answer(roomId, ItemAnswer(stableId, status, if (open != null) open.stored.note else item.note), isNote = false)
        return true
    }

    /** Stores the chosen [photo] at once, or after the running save or read: the page keeps the note when the picker opens, and a new process reads the draft first. */
    fun addPhoto(photo: PhotoPick) { chosenPhoto = photo; goOn() }

    /** Stores the failed photo again. */
    fun retryPhoto() { failedPhoto?.let { storePhoto(it.first) } }

    /** Gives up the failed photo. A step that waits for it can then be done. Like [retryPhoto] it does nothing during a save or a read. */
    fun dropPhoto() { if (!isBusy) { failedPhoto = null; goOn() } }

    private fun storePhoto(photo: PhotoPick) = update {
        isSaving = true
        failedPhoto = savePhoto(photo)?.let { photo to it }
        isBehind = false // core decides the gaps, so the draft is read again
        isSaving = false
    }

    /** Replaces the text of [note]. A step that the screen has not done yet waits until this text is stored too. */
    fun type(text: String) = setText(text, undo = null)

    /** Adds [phrase] behind the text of [at] as a sentence of its own. A missing full stop goes before the spaces at the end. A blank text, and one that ends with a new line, stays as it is.
     * Does nothing when another note or another text is open now, for example after a second tap. */
    fun insert(at: NoteEdit, phrase: String) {
        if (note?.place != at.place || note?.text != at.text) return
        val typed = at.text.trimEnd()
        val space = at.text.drop(typed.length)
        val before = if (typed.isEmpty() || space.any { it in "\n\u000B\u000C\r\u2028\u2029" }) at.text else typed + (if (typed.last() in ".!?") "" else ".") + space.ifEmpty { " " }
        setText(before + phrase, undo = at.text)
    }

    /** Gives back the text before the last phrase, while [NoteEdit.undo] holds it. */
    fun undoPhrase() { note?.undo?.let(::type) }

    private fun setText(text: String, undo: String?) {
        note = note?.copy(text = text, undo = undo)
        undoing?.cancel()
        if (undo != null) undoing = scope.launch { undoTime(); note = note?.copy(undo = null) }
        goOn()
        typing?.cancel(); isPauseOver = false
        typing = scope.launch { pause(); if (isBusy) isPauseOver = true else ask(KeepNote) }
        if (!isStored && limit?.isActive != true) limit = scope.launch { longest(); ask(KeepNote) } // a later change does not move it
    }

    /** Gives [next] to the screen, at once or after the running save and the save of typed text. [OpenNote] is done here. While a failed save or photo has no answer, no new step is taken. [KeepNote] waits only for the answer to a failed save. */
    fun ask(next: CaptureStep) {
        if (next == KeepNote) asked = asked ?: next else if (failed == null && failedPhoto == null) asked = next
        goOn()
    }

    /** The screen has done [step]. A step that still waits stays. */
    fun stepDone() { if (step != null) asked = null }

    /** Stores the failed save again, and for a note the text that is open now. A step that waits for it stays. */
    fun retry() { if (isNoteFailed) { failed = null; goOn() } else failed?.let { store(it, draftOfSave) } }

    /** Gives up the failed save, and with a failed note also its text. A step that waits for it can then be done.
     * After a failed rating no note opens, and typed text is stored. If the stored answer of the note is unclear and nothing was asked for, that waits for the next step or request. */
    fun keepRecorded() {
        if (isNoteFailed) note = null
        else if (asked is OpenNote || asked == null && note?.place !in unsure) asked = KeepNote
        failed = null
        goOn()
    }

    /** Goes back to the text of a failed note. The step that waits for it is dropped, and the pause and the longest time end: only the next change, step or request stores the text. */
    fun keepEditing() { if (isNoteFailed) { failed = null; asked = null; typing?.cancel(); limit?.cancel() } }

    /** Stores typed text for the step that was asked for, and opens the note that was asked for. [hasRead] is true right after a read, so a read is not repeated without end. */
    private fun goOn(hasRead: Boolean = false) {
        if (isStored) limit?.cancel() // the next change starts a new time
        val photo = chosenPhoto
        if (photo != null && !isBusy) { chosenPhoto = null; return storePhoto(photo) }
        val next = asked
        val open = note
        if (isBusy || failed != null || next == null) return // a failed photo does not hold back typed text
        if (open != null && open.place in unsure) {
            if (!hasRead) return reread()
            isNoteSave = true
            failed = RoomSave(lastDraft?.inspectionId.orEmpty(), open.roomId, listOf(open.typed)) // not sent, because its status can be old
            return
        }
        if (open != null && open.typed != open.stored) { if (next == KeepNote) asked = null; return answer(open.roomId, open.typed, isNote = true) } // text typed during this save waits for its own pause
        if (isBehind && next != KeepNote) return reread()
        if (next != KeepNote && (next !is OpenNote || failedPhoto != null)) return
        asked = null
        if (next is OpenNote && open?.place != next.roomId to next.stableId) item(next.roomId, next.stableId)?.let { item -> item.status?.let { note = NoteEdit(next.roomId, ItemAnswer(item.stableId, it, item.note), item.note.orEmpty()) } }
    }

    private fun item(roomId: String, stableId: String) = draft?.rooms?.find { it.progress.roomInstanceId == roomId }?.items?.find { it.stableId == stableId }

    private fun answer(roomId: String, answer: ItemAnswer, isNote: Boolean) {
        isNoteSave = isNote
        store(RoomSave(lastDraft?.inspectionId.orEmpty(), roomId, listOf(answer)), lastDraft)
    }

    private fun store(command: RoomSave, shown: CaptureDraft?) = update {
        draftOfSave = shown
        isSaving = true
        failed = command.takeUnless { save(it) }
        isBehind = failed == null && isNoteSave && (asked ?: KeepNote) == KeepNote
        if (failed != null && isNoteSave) asked = asked ?: KeepNote // for a second try
        isSaving = false
        val answer = command.answers.single()
        val place = command.roomInstanceId to answer.stableId
        val open = note?.takeIf { it.place == place }
        if (failed == null) { unsure -= place; note = open?.copy(stored = answer) ?: note }
        else if (open != null || item(place.first, place.second)?.status != null) unsure += place // an item without a status has no older answer to protect
    }

    /** Runs [write] and then reads the draft, also after a failed save: core decides the status and the gaps on the page. */
    private fun update(write: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        scope.launch {
            write()
            if (!isBehind) { draft = read(); lastRead = draft ?: lastRead; endDoubts() }
            isBusy = false
            if (isPauseOver) { isPauseOver = false; asked = asked ?: KeepNote }
            goOn(hasRead = !isBehind)
        }
    }

    /** A read that shows the status of an item ends its doubt, and its open note takes that answer. [NoteEdit.text] stays as the user typed it. */
    private fun endDoubts() {
        for (place in unsure) item(place.first, place.second)?.let { item -> item.status?.let { status ->
            unsure -= place
            note = note?.let { if (it.place == place) it.copy(stored = ItemAnswer(item.stableId, status, item.note)) else it }
        } }
    }
}

/** True only when core confirms [command]. Blocking. */
fun RoomSaver.stores(command: RoomSave): Boolean = try { save(command) == SaveOutcome.Saved } catch (e: Exception) { false }
