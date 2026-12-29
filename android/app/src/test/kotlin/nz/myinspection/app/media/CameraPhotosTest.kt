package nz.myinspection.app.media

import java.io.*
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.media.*

/** The real order of the steps over a fake bitmap, which is a String here. */
class CameraPhotosTest {
    private val target = PhotoTarget("room-1", itemStableId = "KIT-BENCH-01"); private val medium = PhotoQualityProfile.MEDIUM

    private class Steps(val size: Int = 4000, val decodes: Boolean = true, val end: () -> PhotoIngestOutcome = { PhotoIngestOutcome.AlreadyInRoom }) : CameraSteps<String> {
        val calls = mutableListOf<Any?>(); var id = ""; var part: PhotoCut? = null
        override fun bounds(jpeg: ByteArray) = (size to size * 3 / 4).also { calls.add("bounds ${jpeg.size}") }
        override fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int) = "bitmap".takeIf { decodes }.also { calls.add("decode ${jpeg.size} 1/$sampleSize"); part = cut }
        override fun ingest(bitmap: String, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?): PhotoIngestOutcome {
            calls.add(listOf(bitmap, ExifOrientation.transformFor(orientation), target, takenAtMs, profile, replaces)); id = photoId; return end()
        }
        override fun recycle(bitmap: String) { calls.add("recycle $bitmap") }
        override fun storedPath(photoId: String): String? = null
    }

    /** Pictures are lists of rows here, so a test sees which part is stored. */
    private class Pictures : CameraSteps<List<String>> {
        val whole = List(6) { y -> List(8) { x -> 'A' + y * 8 + x }.joinToString("") }; var stored = emptyList<String>()
        override fun bounds(jpeg: ByteArray) = 8 to 6
        override fun decode(jpeg: ByteArray, cut: PhotoCut, sampleSize: Int) = whole.subList(cut.top, cut.bottom).map { it.substring(cut.left, cut.right) }
        override fun ingest(bitmap: List<String>, orientation: Int, photoId: String, target: PhotoTarget, takenAtMs: Long, profile: PhotoQualityProfile, replaces: String?) =
            PhotoIngestOutcome.AlreadyInRoom.also { stored = bitmap.turned(ExifOrientation.transformFor(orientation).rotationDegrees) }
        override fun recycle(bitmap: List<String>) = Unit
        override fun storedPath(photoId: String): String? = null
    }

    private fun save(steps: Steps, degrees: Int = 0, budget: Long = 40_000_000, cut: PhotoCut = PhotoCut(0, 0, steps.size, steps.size * 3 / 4)) = CameraPhotos({ medium }, { budget }, steps).save(TakenPhoto(ByteArray(3), degrees, 1_700L, cut), target, "old-$degrees")

    @Test fun `a photo is decoded near its stored size, turned upright, and stored for its target with the time of the shutter`() {
        val ids = listOf(0, 90, 180, 270).map { degrees ->
            val steps = Steps(); assertEquals(PhotoIngestOutcome.AlreadyInRoom, save(steps, degrees))
            assertEquals(listOf<Any?>("bounds 3", "decode 3 1/2", listOf("bitmap", OrientationTransform(degrees, false), target, 1_700L, medium, "old-$degrees"), "recycle bitmap"), steps.calls); steps.id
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

    @Test fun `the stored photo is the part that the preview showed, at each turn`() {
        // The user sees the columns 1 to 4 and the rows 2 to 4 of the upright photo. CameraX gives that part in the pixels before the turn.
        mapOf(0 to PhotoCut(1, 2, 5, 5), 90 to PhotoCut(2, 1, 5, 5), 180 to PhotoCut(3, 1, 7, 4), 270 to PhotoCut(3, 1, 6, 5)).forEach { (degrees, cut) ->
            val steps = Pictures(); CameraPhotos({ medium }, { 1_000 }, steps).save(TakenPhoto(ByteArray(3), degrees, 1_700L, cut), target)
            assertEquals(steps.whole.turned(degrees).subList(2, 5).map { it.substring(1, 5) }, steps.stored, "$degrees degrees")
        }
    }

    @Test fun `the memory and the sample size count the cut only, and a cut that does not lie in the photo stores nothing`() {
        val half = PhotoCut(100, 0, 600, 750) // 500 x 750 pixels need 1.5 MB, and a turn needs them twice.
        assertEquals(PhotoIngestOutcome.AlreadyInRoom, save(Steps(1000), 90, 3_000_000, half)); assertIs<PhotoIngestOutcome.RejectedTooLarge>(save(Steps(1000), 90, 2_999_999, half))
        val narrow = Steps(); save(narrow, cut = PhotoCut(0, 0, 1800, 3000)); assertEquals("decode 3 1/1", narrow.calls[1], "half of it is shorter than a stored photo")
        listOf(PhotoCut(-1, 0, 9, 9), PhotoCut(0, -1, 9, 9), PhotoCut(0, 0, 1001, 9), PhotoCut(0, 0, 9, 751), PhotoCut(9, 0, 9, 9), PhotoCut(0, 9, 9, 9)).forEach { cut ->
            val steps = Steps(1000); assertIs<PhotoIngestOutcome.RejectedUndecodable>(save(steps, cut = cut), "$cut"); assertEquals(listOf<Any?>("bounds 3"), steps.calls)
        }
    }

    @Test fun `the edges of the cut move inward to whole steps of the sample size, so a decode mixes no pixel from outside into the photo`() {
        listOf(1 to PhotoCut(1, 3, 1922, 1500), 2 to PhotoCut(2, 4, 3842, 2998), 4 to PhotoCut(4, 4, 7684, 2996)).zip(listOf(PhotoCut(1, 3, 1922, 1500), PhotoCut(1, 3, 3843, 2999), PhotoCut(1, 3, 7687, 2999))).forEach { (read, shown) ->
            val steps = Steps(8000); save(steps, cut = shown); assertEquals("decode 3 1/${read.first}" to read.second, steps.calls[1] to steps.part)
        }
        val shown = PhotoCut(1, 3, 3843, 2999) // 3840 x 2994 pixels of it are read, which makes 1920 x 1497. They need 11.5 MB, and a turn needs them twice.
        assertEquals(PhotoIngestOutcome.AlreadyInRoom, save(Steps(8000), 90, 22_993_920, shown)); assertIs<PhotoIngestOutcome.RejectedTooLarge>(save(Steps(8000), 90, 22_993_919, shown))
        listOf(PhotoCut(1, 3, 3843, 4), PhotoCut(1, 3, 2, 3845), PhotoCut(1, 1, 7687, 3)).forEach { thin -> val steps = Steps(8000); assertIs<PhotoIngestOutcome.RejectedUndecodable>(save(steps, cut = thin), "$thin"); assertNull(steps.part) }
    }

    @Test fun `a size fits when its whole photo can be stored now after a quarter turn`() {
        fun fits(profile: PhotoQualityProfile, width: Int, height: Int) = CameraPhotos({ profile }, { 104_000_000 }, Steps()).fits(width, height) // what PhotoMemoryBudget gives an app with a limit of 256 MB that uses 60 MB
        PhotoQualityProfile.entries.forEach { assertTrue(fits(it, it.maximumLongEdgePx, it.maximumLongEdgePx * 3 / 4), "the size that the camera asks for at $it") }
        assertEquals(listOf(true, false, false, true), listOf(fits(PhotoQualityProfile.EXTRA_HIGH, 4080, 3060), fits(PhotoQualityProfile.EXTRA_HIGH, 8160, 6120), fits(PhotoQualityProfile.HIGH, 4000, 3000), fits(PhotoQualityProfile.LOW, 8160, 6120)))
    }
}

private fun List<String>.turned(degrees: Int): List<String> = if (degrees == 0) this else first().indices.map { x -> asReversed().map { it[x] }.joinToString("") }.turned(degrees - 90)
