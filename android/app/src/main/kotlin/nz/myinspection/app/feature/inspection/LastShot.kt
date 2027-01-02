package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** What the camera page shows and offers for the last photo that core has: the recorded status of its item, and each adverse status as one tap. It moves no photo run.
 * It holds no activity. [scope] outlives the page and runs on the main thread, where the page also calls this. [read] gives null and [save] gives false when they fail; neither throws, and both call core off the main thread. */
class LastShot(private val scope: CoroutineScope, private val read: suspend () -> CaptureDraft?, private val save: suspend (RoomSave) -> Boolean) {
    /** The room or the item of the last photo that core has, from the end of the read after that photo. Null before the first one. */
    var photo by mutableStateOf<PhotoPick?>(null)
        private set
    private var draft by mutableStateOf<CaptureDraft?>(null)
    /** True while core stores a status, until the page has read the item again. */
    var isBusy by mutableStateOf(false)
        private set
    private var failed by mutableStateOf<Pair<RoomSave, CaptureDraft>?>(null)
    /** Names the status that core did not confirm, and its item. While it is there, the page offers `Try again` and `Keep recorded status`. */
    val problem: String? get() = failed?.let { (command, draft) -> draft.failure(command, isNote = false) }
    private var closing: CameraPage<*>? = null
    /** The item of [photo] as core held it at the last read. Null without a photo, for a photo of a room and after a failed read. */
    val item: CaptureItem? get() = photo?.let { item(it.roomId, it.stableId) }
    private fun item(roomId: String, stableId: String?) = draft?.rooms?.find { it.progress.roomInstanceId == roomId }?.items?.find { it.stableId == stableId }
    /** The adverse statuses that core allows for [item], in the order of the template. */
    val choices: List<String> get() = draft?.let { item?.adverse(it.type) }.orEmpty()

    /** Runs [store] for a photo of [pick]. When core has the photo, it becomes the last one, with its item as core holds it after the photo. A photo that failed changes nothing here. */
    suspend fun added(pick: PhotoPick, store: suspend () -> PhotoProblem?): PhotoProblem? = store() ?: run { draft = read(); photo = pick; null }

    /** True when a capture, `Skip`, an import, `Retake` or a status can start: [camera] can take a photo, and no status is on its way or waits after a failure. */
    fun isFree(camera: CameraPage<*>): Boolean = camera.canTake && !isBusy && failed == null

    /** Stores the adverse [status] for [item] with the note that the item has, because core replaces the note. Does nothing when [isFree] is false, when [choices] does not offer the status or when the item already has it. */
    fun choose(status: String, camera: CameraPage<*>) {
        val now = item; val shown = draft; val roomId = photo?.roomId
        if (now == null || shown == null || roomId == null || status !in choices || status == now.status || !isFree(camera)) return
        store(RoomSave(shown.inspectionId, roomId, listOf(ItemAnswer(now.stableId, status, now.note))), shown)
    }

    /** Stores the failed status again. Does nothing while that runs. */
    fun retry() { failed?.let { (command, shown) -> if (!isBusy) store(command, shown) } }
    /** Gives the failed status up and writes nothing. Does nothing during a second try. */
    fun keepRecorded() { if (!isBusy) failed = null }
    /** Closes [camera], at once or after the status that core stores now. A failed status keeps it open. */
    fun close(camera: CameraPage<*>) { if (isBusy) closing = camera else if (failed == null) camera.close() }

    private fun store(command: RoomSave, shown: CaptureDraft) {
        isBusy = true
        scope.launch {
            val isSaved = save(command); draft = read()
            failed = (command to shown).takeUnless { isSaved || command.answers.single().let { item(command.roomInstanceId, it.stableId)?.status == it.status } } // not [item]: the last photo can be another one by now
            isBusy = false; closing?.let { closing = null; close(it) }
        }
    }
}
