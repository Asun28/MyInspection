package nz.myinspection.app.feature.inspection

import java.io.InputStream
import kotlin.coroutines.cancellation.CancellationException
import nz.myinspection.app.media.*
import nz.myinspection.core.application.CaptureDraft
import nz.myinspection.core.media.PhotoTarget

/** A photo for a room, or for the item [stableId] in it. [source] is the address outside the app of a chosen photo, and empty for the camera. */
data class PhotoPick(val roomId: String, val stableId: String?, val source: String)

/** Why core did not take a chosen photo, in the [words] of the page. */
enum class PhotoProblem(val words: String) {
    NOT_READABLE("This file can’t be read as a photo."), TOO_LARGE("The photo needs more memory than is free now."),
    ALREADY_IN_ROOM("This photo is already used in this room."), NOT_STORED("It is not stored on this device.")
}

/** Stores [pick] from the stream that [open] gives, and returns why core did not take it, or null when it did. Blocking. */
fun PhotoImport.problem(pick: PhotoPick, open: () -> InputStream?): PhotoProblem? = pick.problem { target -> open()?.let { save(it, target) } }

/** Stores [photo] of the camera for the target of [pick], with the same answers. Blocking. */
fun CameraPhotos.problem(pick: PhotoPick, photo: TakenPhoto): PhotoProblem? = pick.problem { save(photo, it) }

private fun PhotoPick.problem(save: (PhotoTarget) -> PhotoIngestOutcome?): PhotoProblem? = try {
    when (save(PhotoTarget(roomId, itemStableId = stableId))) {
        is PhotoIngestOutcome.Recorded -> null
        is PhotoIngestOutcome.RejectedTooLarge -> PhotoProblem.TOO_LARGE
        null, is PhotoIngestOutcome.RejectedUndecodable -> PhotoProblem.NOT_READABLE
        PhotoIngestOutcome.AlreadyInRoom -> PhotoProblem.ALREADY_IN_ROOM
        is PhotoIngestOutcome.RejectedByGuard, PhotoIngestOutcome.Unavailable -> PhotoProblem.NOT_STORED
    }
} catch (e: CancellationException) { throw e } catch (e: Exception) { PhotoProblem.NOT_STORED }
catch (e: OutOfMemoryError) { PhotoProblem.TOO_LARGE } // the check before the decode can be wrong, because other code takes memory too

/** Names the target of the photo [pick] that core did not take, and what the user can do. An item or a room that is not in this draft has no name here. */
fun CaptureDraft?.failure(pick: PhotoPick, problem: PhotoProblem): String {
    val room = this?.rooms?.find { it.progress.roomInstanceId == pick.roomId }
    val item = room?.items?.find { it.stableId == pick.stableId }?.let { " for ${it.text}" }.orEmpty()
    return "Couldn’t save the ${if (pick.stableId == null) "room photo" else "photo"}$item${room?.let { " in ${it.name}" }.orEmpty()}. ${problem.words}"
}

/** What the camera names as its target: the item of [pick], or its room. Null without a draft that holds it. */
fun CaptureDraft?.target(pick: PhotoPick): String? = this?.rooms?.find { it.progress.roomInstanceId == pick.roomId }?.let { room -> room.items.find { it.stableId == pick.stableId }?.text ?: room.name }

/** The one message of the camera page. [isLate] says that the camera gives no picture, and [failure] has the words for a photo that core did not take. */
fun CameraPage<*>.message(isLate: Boolean, failure: (PhotoProblem) -> String): String? = when {
    isBusy -> "Saving…"
    failed != null -> failed?.second?.let(failure)
    isLate -> "The camera can’t be opened. Close other apps that use it, or import a photo."
    isMissed -> "Couldn’t take the photo. Try again, or import a photo."
    else -> "Photo added".takeIf { isAdded }
}

enum class CameraTap { OPEN, EXPLAIN, ASK }

/** What a tap on `Take photo` does. After a refusal Android wants the reason before the next question, so a tap first shows it. Only a tap asks. */
fun cameraTap(isGranted: Boolean, needsReason: Boolean, isReasonShown: Boolean): CameraTap = if (isGranted) CameraTap.OPEN else if (needsReason && !isReasonShown) CameraTap.EXPLAIN else CameraTap.ASK
