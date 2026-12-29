package nz.myinspection.core.report.html

import java.io.Closeable
import java.io.IOException
import java.lang.management.ManagementFactory
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import nz.myinspection.core.model.PhotoSnapshot
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.ReportPhoto
import nz.myinspection.core.report.ReportTestFixtures
import nz.myinspection.core.report.content.ReportContentProjector

/** Issue 616: renderTo appends what render returns, in document order, to a sink that keeps no text. */
class ReportHtmlStreamTest {
    /** 6,144 to 6,146 bytes: two Base64 pieces or more, one picture per remainder modulo 3. */
    private val sized = ReportImageSource { photo, _ ->
        val size = mapOf("photo-room" to 6_144, "photo-public" to 6_145, "photo-private" to 6_146).getValue(photo.id)
        EmbeddedImage("image/jpeg", ByteArray(size) { (it * 31 + size).toByte() })
    }
    private val landlord = ReportHtmlFixtures.content(Audience.LANDLORD, includePrivacyPhotos = true)
    @Test fun `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound`() {
        val cases = listOf(
            ReportHtmlRenderer(sized) to ReportHtmlFixtures.content(Audience.LANDLORD, true, ReportHtmlFixtures.provenance()),
            ReportHtmlRenderer(sized) to ReportHtmlFixtures.content(Audience.TENANT),
            ReportHtmlRenderer(ReportHtmlFixtures.noImages) to ReportHtmlFixtures.content(),
            ReportHtmlRenderer(ReportHtmlFixtures.images, HtmlImageBounds(4, 6)) to ReportHtmlFixtures.content(),
        )
        // The first 16 hex digits of the SHA-256 of render(): the text of master e88c1f81 with the style of issue 813 and without the time of the imported photo, with the words of the photo scope, the phone layout of the items, the signature block, the readable times with the first sentence of the disclaimer, the words for code names and the words for the template, derived without application code.
        val base = listOf("eba41774789bfb1f", "6154119b8352b200", "b68b3fdd8f16b19d", "06528f78c0c4f1e5")
        cases.forEachIndexed { index, (renderer, content) ->
            val streamed = Sink(MessageDigest.getInstance("SHA-256")).also { renderer.renderTo(content, it) }
            val rendered = MessageDigest.getInstance("SHA-256").digest(renderer.render(content).toByteArray(Charsets.UTF_8))
            val digests = listOf(streamed.digest!!.digest(), rendered).map { HexFormat.of().formatHex(it).take(16) }
            assertEquals(listOf(base[index], base[index]), digests, "case $index")
        }
    }
    @Test fun `each picture is read only after everything before its figure reached the sink`() {
        val sink = Sink()
        val readAt = mutableListOf<Long>()
        ReportHtmlRenderer({ photo, max -> readAt += sink.length; sized.read(photo, max) }).renderTo(landlord, sink)
        val html = ReportHtmlRenderer(sized).render(landlord)
        assertEquals(Regex("<figure [^>]*>\n").findAll(html).map { it.range.last + 1L }.toList(), readAt)
        assertEquals(html.length.toLong(), sink.length)
    }
    @Test fun `a failed write reaches the caller at once, no later picture is read and the sink stays open`() {
        // The first append past this offset is inside the Base64 text of the first picture.
        val sink = Sink(failAt = ReportHtmlRenderer(sized).render(landlord).indexOf(";base64,") + 100L)
        var reads = 0
        val thrown = assertFailsWith<IOException> {
            ReportHtmlRenderer({ photo, max -> reads++; sized.read(photo, max) }).renderTo(landlord, sink)
        }
        assertSame(sink.failure, thrown)
        assertEquals(1, reads, "a picture was read after the failed write")
        assertFalse(sink.closed, "renderTo closed the caller's sink")
    }
    /** ThreadMXBean counts what the calling thread allocates on the JVM: a proxy, not an Android peak. */
    @Test fun `twelve 2 MiB pictures stream with at most half the allocation of render and no append of 65,536 characters`() {
        val shots = (1..12).map { PhotoSnapshot("hash-$it", "camera", 1_755_303_000_000L, false) }
        val photos = shots.mapIndexed { index, shot -> ReportPhoto("photo-$index", shot, false, "1.2.$index", 1L) }
        val report = ReportTestFixtures.report(photos, emptyList(), ReportTestFixtures.canonical().copy(photos = shots))
        val content = ReportContentProjector().project(report, Audience.LANDLORD)
        val bytes = ByteArray(2 * 1024 * 1024) { it.toByte() }
        val renderer = ReportHtmlRenderer({ _, _ -> EmbeddedImage("image/jpeg", bytes) })
        val sink = Sink()
        val streamed = allocated { renderer.renderTo(content, sink) }
        val rendered = allocated { renderer.render(content) }
        assertTrue(streamed * 2 <= rendered, "renderTo allocated $streamed B, render $rendered B")
        assertTrue(sink.longest < 65_536, "an append of ${sink.longest} characters; one picture is 2,796,204")
    }
    private fun allocated(run: () -> Unit): Long = (ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean).let { t ->
        repeat(2) { run() }
        List(5) { t.currentThreadAllocatedBytes.also { run() }.let { t.currentThreadAllocatedBytes - it } }.sorted()[2]
    }
    /** Counts and, given a digest, hashes the UTF-8 it receives without keeping it; past [failAt] it throws. */
    private class Sink(val digest: MessageDigest? = null, private val failAt: Long = Long.MAX_VALUE) : Appendable, Closeable {
        val failure = IOException("disk full")
        var length = 0L
        var longest = 0
        var closed = false
        override fun close() { closed = true }
        override fun append(csq: CharSequence?): Sink = append(csq, 0, csq!!.length)
        override fun append(c: Char): Sink = append(c.toString())
        override fun append(csq: CharSequence?, start: Int, end: Int): Sink = apply {
            if (length + end - start > failAt) throw failure
            digest?.update(csq!!.subSequence(start, end).toString().toByteArray(Charsets.UTF_8))
            length += end - start
            longest = maxOf(longest, end - start)
        }
    }
}
