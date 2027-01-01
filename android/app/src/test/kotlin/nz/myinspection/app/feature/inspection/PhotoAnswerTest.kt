package nz.myinspection.app.feature.inspection

import java.io.*
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.media.*
import nz.myinspection.core.media.*

/** What the page says when a save ends with an error. CapturePhotoTest has the other ends. */
class PhotoAnswerTest {
    private val pick = PhotoPick("r1", "sink", ""); private val photo = TakenPhoto(ByteArray(9), 0, 7, PhotoCut(0, 0, 9, 9))

    /** The camera with one of [ends] for each save in turn. An end sets [stored] when core recorded the photo. */
    private class Camera(vararg val ends: Camera.() -> PhotoIngestOutcome) : CameraSteps<ByteArray> {
        val saves = mutableListOf<List<Any?>>(); var stored: String? = null; val photos = CameraPhotos({ PhotoQualityProfile.MEDIUM }, { 1_000 }, this)
        override fun bounds(jpeg: ByteArray) = jpeg.size to jpeg.size
        override fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int) = jpeg
        override fun ingest(bitmap: ByteArray, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?): PhotoIngestOutcome { saves.add(listOf(bitmap, target, takenAtMs, replaces)); return ends[saves.size - 1]() }
        override fun recycle(bitmap: ByteArray) = Unit
        override fun storedPath(photoId: String) = stored
    }

    @Test fun `an error before the record has its problem, and after the record the photo is added`() {
        fun after(isRecorded: Boolean, error: Throwable) = Camera({ if (isRecorded) stored = "path"; throw error }).photos.problem(pick, photo)
        val errors = listOf(IOException("disk full"), OutOfMemoryError())
        assertEquals(listOf(PhotoProblem.NOT_STORED, PhotoProblem.TOO_LARGE), errors.map { after(false, it) }); assertEquals(listOf(null, null), errors.map { after(true, it) })
        listOf(false, true).forEach { assertFailsWith<CancellationException> { after(it, CancellationException()) }; assertFailsWith<StackOverflowError> { after(it, StackOverflowError()) } }
    }

    @Test fun `an import that runs out of memory reads as too large, and a fault of the code goes through as before`() {
        fun after(error: Throwable) = PhotoImport(File("no-folder")) { _, _, _, _ -> throw error }.problem(pick) { "".byteInputStream() }
        assertEquals(PhotoProblem.TOO_LARGE, after(OutOfMemoryError()))
        assertFailsWith<CancellationException> { after(CancellationException()) }; assertFailsWith<StackOverflowError> { after(StackOverflowError()) }
    }

    @Test fun `a photo whose save runs out of memory stays, and a second try stores the same JPEG for the same item with its first time`() {
        val camera = Camera({ throw OutOfMemoryError() }, { PhotoIngestOutcome.Recorded("p", "path", false, null) })
        val page = CameraPage<TakenPhoto>(CoroutineScope(Dispatchers.Unconfined), { 7 }, { awaitCancellation() }) { camera.photos.problem(pick, it) }
        page.take { photo }; assertEquals(photo to PhotoProblem.TOO_LARGE, page.failed); page.retry(); assertTrue(page.isAdded)
        assertEquals(List(2) { listOf(photo.jpeg, PhotoTarget("r1", itemStableId = "sink"), 7L, null) }, camera.saves)
    }
}
