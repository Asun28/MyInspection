package nz.myinspection.app.media

import java.io.*
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.media.*

/** The real order of the steps over a fake bitmap, which is a String here. */
class CameraPhotosTest {
    private val target = PhotoTarget("room-1", itemStableId = "KIT-BENCH-01"); private val medium = PhotoQualityProfile.MEDIUM

    private class Steps(val size: Int = 4000, val decodes: Boolean = true, val end: () -> PhotoIngestOutcome = { PhotoIngestOutcome.AlreadyInRoom }) : CameraSteps<String> {
        val calls = mutableListOf<Any?>(); var id = ""
        override fun bounds(jpeg: ByteArray) = (size to size * 3 / 4).also { calls.add("bounds ${jpeg.size}") }
        override fun decode(jpeg: ByteArray, sampleSize: Int) = "bitmap".takeIf { decodes }.also { calls.add("decode ${jpeg.size} 1/$sampleSize") }
        override fun ingest(bitmap: String, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile): PhotoIngestOutcome {
            calls.add(listOf(bitmap, ExifOrientation.transformFor(orientation), target, takenAtMs, profile)); id = photoId; return end()
        }
        override fun recycle(bitmap: String) { calls.add("recycle $bitmap") }
    }

    private fun save(steps: Steps, degrees: Int = 0, budget: Long = 40_000_000) = CameraPhotos({ medium }, { budget }, steps).save(TakenPhoto(ByteArray(3), degrees, 1_700L), target)

    @Test fun `a photo is decoded near its stored size, turned upright, and stored for its target with the time of the shutter`() {
        val ids = listOf(0, 90, 180, 270).map { degrees ->
            val steps = Steps(); assertEquals(PhotoIngestOutcome.AlreadyInRoom, save(steps, degrees))
            assertEquals(listOf<Any?>("bounds 3", "decode 3 1/2", listOf("bitmap", OrientationTransform(degrees, false), target, 1_700L, medium), "recycle bitmap"), steps.calls); steps.id
        }
        assertEquals(4, ids.toSet().size, "each photo has its own id")
    }

    @Test fun `a photo over the memory limit is refused before its decode, a broken one after it, and a failed save frees its bitmap`() {
        val (large, none, broken, full) = listOf(Steps(1000), Steps(0), Steps(1000, decodes = false), Steps { throw IOException("disk full") }) // 1000 x 750 pixels need 3 MB, and a turn needs them twice.
        assertIs<PhotoIngestOutcome.RejectedTooLarge>(save(large, 90, 5_999_999))
        assertEquals(PhotoIngestOutcome.RejectedUndecodable(0, 0), save(none))
        assertEquals(PhotoIngestOutcome.RejectedUndecodable(1000, 750), save(broken, 90, 6_000_000))
        assertEquals("disk full", assertFailsWith<IOException> { save(full) }.message)
        assertEquals(listOf<Any?>(listOf("bounds 3"), listOf("bounds 3"), listOf("bounds 3", "decode 3 1/1"), "recycle bitmap"), listOf(large.calls, none.calls, broken.calls, full.calls.last()))
    }

    @Test fun `a photo of the camera waits for the end of an import`() = MediaTestDirs.use { dirs ->
        val steps = Steps(); val camera = thread(start = false) { save(steps) }
        PhotoImport(File(dirs.container, "photo-import")) { _, _, _, _ ->
            camera.start(); repeat(500) { if (camera.state != Thread.State.BLOCKED) Thread.sleep(10) }
            PhotoIngestOutcome.Unavailable.also { assertEquals(Thread.State.BLOCKED to emptyList<Any?>(), camera.state to steps.calls) }
        }.save("".byteInputStream(), target)
        camera.join(10_000); assertEquals("recycle bitmap", steps.calls.last())
    }
}
