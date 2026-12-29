package nz.myinspection.app.feature.inspection

import java.io.File
import java.io.IOException
import kotlin.test.*
import nz.myinspection.app.media.*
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
}
