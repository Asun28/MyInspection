package nz.myinspection.app.media

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import nz.myinspection.core.media.PhotoQualityProfile

/** The real encoder steps over fake bitmap operations: each bitmap is a String and each call is recorded. */
class ImportPhotoEncodingTest {
    private val recycled = listOf("recycle decoded", "recycle baked", "recycle scaled")
    private class FakeOps(val size: Int, val height: Int = size, val decodes: Boolean = true, val compressFails: Boolean = false) :
        ImportBitmapOps<String> {
        val calls = mutableListOf<String>()
        override fun bounds(source: File) = (size to height).also { calls += "bounds" }
        override fun orientation(source: File) = 6.also { calls += "orientation" }
        override fun decode(source: File, sampleSize: Int) = "decoded".takeIf { decodes }.also { calls += "decode 1/$sampleSize" }
        override fun bake(bitmap: String, orientation: Int) = "baked".also { calls += "bake $bitmap $orientation" }
        override fun scale(bitmap: String, profile: PhotoQualityProfile) = "scaled".also { calls += "scale $bitmap" }
        override fun compress(bitmap: String, profile: PhotoQualityProfile, output: OutputStream) {
            calls += "compress $bitmap"
            check(!compressFails) { "compress failed" }
            output.write("jpeg of $bitmap".toByteArray())
        }
        override fun recycle(bitmap: String) { calls += "recycle $bitmap" }
    }

    private fun encode(ops: FakeOps, budget: Long, output: OutputStream = ByteArrayOutputStream()) =
        ImportPhotoJpegEncoder(PhotoQualityProfile.MEDIUM, { budget }, ops).encode(File("source.png"), output)

    @Test
    fun `an accepted source is checked before decode, oriented, scaled, compressed and each bitmap is recycled`() {
        val ops = FakeOps(4000)
        val output = ByteArrayOutputStream()
        encode(ops, Long.MAX_VALUE, output)
        val steps = listOf("bounds", "orientation", "decode 1/2", "bake decoded 6", "scale baked", "compress scaled")
        assertEquals(steps + recycled, ops.calls)
        assertContentEquals("jpeg of scaled".toByteArray(), output.toByteArray())
    }

    @Test
    fun `an over-budget source is rejected before decode and an undecodable one after it, both with no output`() {
        val overBudget = FakeOps(20000)
        val undecodable = FakeOps(4000, decodes = false)
        for ((ops, budget, calls) in listOf(
            Triple(overBudget, 1L, listOf("bounds", "orientation")),
            Triple(undecodable, Long.MAX_VALUE, listOf("bounds", "orientation", "decode 1/2")),
        )) {
            val output = ByteArrayOutputStream()
            assertFailsWith<ImportPhotoRejected> { encode(ops, budget, output) }
            assertEquals(calls, ops.calls)
            assertEquals(0, output.size())
        }
    }

    @Test
    fun `turned photos of 12 and 48 megapixels are checked and decoded at the same sample and a rejection names the source`() {
        val need = 35_059_200L // 2000 x 1500 twice and 1440 x 1920
        for ((width, height, decode) in listOf(Triple(4000, 3000, "decode 1/2"), Triple(8000, 6000, "decode 1/4"))) {
            val exact = FakeOps(width, height)
            assertNull(runCatching { encode(exact, need) }.exceptionOrNull(), "the exact need of the sampled decode must pass")
            assertEquals(decode, exact.calls[2])
            val short = FakeOps(width, height)
            val rejected = assertFailsWith<ImportPhotoRejected> { encode(short, need - 1) }
            assertEquals(listOf("bounds", "orientation"), short.calls)
            assertTrue("width=$width, height=$height" in rejected.message.orEmpty(), rejected.message)
        }
    }

    @Test
    fun `a compress that throws still recycles each bitmap`() {
        val ops = FakeOps(4000, compressFails = true)
        assertFailsWith<IllegalStateException> { encode(ops, Long.MAX_VALUE) }
        assertEquals(recycled, ops.calls.takeLast(3))
    }
}
