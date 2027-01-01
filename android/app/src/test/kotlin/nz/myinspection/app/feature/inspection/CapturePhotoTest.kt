package nz.myinspection.app.feature.inspection

import java.io.File
import java.io.IOException
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.media.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*
import nz.myinspection.core.media.PhotoTarget

/** What the page learns from the import of a chosen photo. */
class CapturePhotoTest {
    private val pick = PhotoPick("r1", null, "content://photo/1")

    @Test
    fun `a photo is stored for its room or its item, and each other end of the import has its own problem`() {
        val targets = mutableListOf<PhotoTarget>()
        fun after(outcome: PhotoIngestOutcome, stableId: String? = null) =
            PhotoImport(File("no-folder")) { _, _, _, target -> targets += target; outcome }.problem(pick.copy(stableId = stableId)) { "".byteInputStream() }
        val stored = PhotoIngestOutcome.Recorded("p", "path", false, null)
        assertEquals(listOf(null, null), listOf(after(stored), after(stored, "sink")))
        assertEquals(listOf(PhotoTarget("r1"), PhotoTarget("r1", itemStableId = "sink")), targets)
        assertEquals(listOf(PhotoProblem.TOO_LARGE, PhotoProblem.NOT_READABLE, PhotoProblem.ALREADY_IN_ROOM, PhotoProblem.NOT_STORED, PhotoProblem.NOT_STORED),
            listOf(PhotoIngestOutcome.RejectedTooLarge(1, 1, 2, 1), PhotoIngestOutcome.RejectedUndecodable(0, 0), PhotoIngestOutcome.AlreadyInRoom,
                PhotoIngestOutcome.RejectedByGuard("path", true), PhotoIngestOutcome.Unavailable).map { after(it) })
        val unused = PhotoImport(File("no-folder")) { _, _, _, _ -> fail("no stream") }
        assertEquals(listOf(PhotoProblem.NOT_READABLE, PhotoProblem.NOT_STORED), listOf(unused.problem(pick) { null }, unused.problem(pick) { throw IOException("gone") }))
    }

    @Test
    fun `the camera names its item or its room, and shows one message at a time`() {
        val draft = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, listOf(CaptureRoom(RoomProgress("r1", "R", "BEDROOM 2", 1, 0, false, true), listOf(CaptureItem("wall", "Wall", emptyList(), null, null, emptyList())))))
        assertEquals(listOf("Wall", "Bedroom 2", null, null), listOf(draft.target(pick.copy(stableId = "wall")), draft.target(pick), draft.target(pick.copy(roomId = "r2")), null.target(pick)))
        val answer = CompletableDeferred<PhotoProblem?>()
        val page = CameraPage<String>(CoroutineScope(Dispatchers.Unconfined), { 0 }) { if (it == "slow") answer.await() else null }
        fun words() = listOf(false, true).map { isLate -> page.message(isLate) { "No. ${it.words}" } }
        val late = "The camera can’t be opened. Close other apps that use it, or import a photo."
        assertEquals(listOf(null, late), words())
        page.take { null }; assertEquals(listOf("Couldn’t take the photo. Try again, or import a photo.", late), words())
        page.take { "quick" }; assertEquals(listOf("Photo added", late), words())
        page.take { "slow" }; assertEquals(listOf("Saving…", "Saving…"), words())
        answer.complete(PhotoProblem.NOT_STORED); assertEquals(List(2) { "No. It is not stored on this device." }, words())
    }

    @Test fun `the first tap asks Android, a tap after a refusal shows the reason once, and a permission opens the camera`() {
        val taps = listOf(cameraTap(false, false, false), cameraTap(false, true, false), cameraTap(false, true, true), cameraTap(false, false, true), cameraTap(true, true, false))
        assertEquals("ASK EXPLAIN ASK ASK OPEN", taps.joinToString(" "))
    }
}
