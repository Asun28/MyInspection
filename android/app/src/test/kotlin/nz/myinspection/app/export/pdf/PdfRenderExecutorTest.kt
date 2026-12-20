package nz.myinspection.app.export.pdf

import java.io.OutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.ImagePurpose
import nz.myinspection.core.report.TextFontRole
import nz.myinspection.core.report.TextLanguage
import nz.myinspection.core.report.TextMetricSnapshot
import nz.myinspection.core.report.TextStyle
import nz.myinspection.core.report.pdf.*
class PdfRenderExecutorTest {
    private val ops = listOf("a", "b", "c").map { PdfImageOp(PdfImagePlacement(it, ImagePurpose.INLINE, 4, 8, 12, 9), 9, 7) }
    private val program = program(ops.take(2), emptyList(), ops.drop(2))
    private val run = listOf("create", "start:1:595x842", "draw:1", "draw:1", "finish:1", "start:2:595x842", "finish:2")
        .plus(listOf("start:3:595x842", "draw:3", "finish:3", "write", "close"))

    /** Longer than its 20 pt box, and its snapshot role and size are not the ones its language and style would give. */
    private val line = PdfTextOp(
        "A line far wider than its box", TextLanguage.EN, TextStyle.TITLE, 40, 60, 20, 14, 71.25,
        TextMetricSnapshot(TextStyle.TITLE, TextLanguage.EN, TextFontRole.CJK_FALLBACK, 9.5, 11.25, -8.0, 2.0),
    )

    /** The caller's stream: the executor hands it to the document and must never close it. */
    private val out = object : OutputStream() {
        override fun write(b: Int) = Unit
        override fun close() = throw AssertionError("the executor closed the caller's stream")
    }

    @Test
    fun `pages run in order one at a time with their ops unchanged, then write and close, and only that returns`() {
        val cases = mapOf(
            emptySet<String>() to run,
            setOf("create") to listOf("create"),
            setOf("start:3:595x842") to run.take(8) + "close",
            setOf("draw:1") to listOf("create", "start:1:595x842", "draw:1", "finish:1", "close"),
            setOf("finish:1") to run.take(5) + "close",
            setOf("draw:3", "finish:3") to run.take(10) + "close",
            setOf("finish:3", "close") to run.take(10) + "close",
            setOf("write") to run,
            setOf("close") to run,
        )
        for ((failing, expected) in cases) {
            val document = FakeDocument(failing, out)
            val result = runCatching { PdfRenderExecutor(document::create).execute(program, out) }

            assertEquals(expected, document.events, "$failing")
            assertEquals(failing.isEmpty(), result.isSuccess, "$failing: $result")
            result.exceptionOrNull()?.let { assertEquals(IllegalStateException::class, it::class, "$failing") }
            if (failing.isEmpty()) assertEquals<List<PdfDrawOp>>(ops, document.drawn)
        }
    }

    @Test
    fun `a text op reaches the canvas with its measured line, role, size and baseline, not wrapped or shortened`() {
        val drawn = mutableListOf<List<Any>>()
        val canvas = PdfTextCanvas { text, role, size, x, y -> drawn += listOf(text, role, size, x, y) }
        PdfPageOps(canvas, PdfImageBridge(FakeImages(mutableListOf()))).draw(line)
        assertEquals(listOf(listOf<Any>("A line far wider than its box", TextFontRole.CJK_FALLBACK, 9.5, 40, 71.25)), drawn)
    }

    @Test
    fun `each picture goes through the delivered bridge and is recycled before the next op, across pages`() {
        fun picture(id: String) = listOf("open:$id", "close:$id", "open:$id", "close:$id", "picture:$id", "recycle:$id")
        val page1 = listOf("start:1:595x842", "draw:1") + picture("a") + listOf("draw:1", "text", "draw:1")
        val cases = mapOf(
            null to page1 + picture("b") + listOf("finish:1", "start:2:595x842", "draw:2") + picture("c"),
            "b" to page1 + listOf("open:b", "close:b", "open:b", "close:b", "finish:1"),
        )
        for ((undecodable, expected) in cases) {
            val document = FakeDocument(emptySet(), out)
            val images = FakeImages(document.events, undecodable)
            document.drawer = PdfPageOps({ _, _, _, _, _ -> document.events += "text" }, PdfImageBridge(images))::draw
            val result = runCatching {
                PdfRenderExecutor(document::create).execute(program(listOf(ops[0], line, ops[1]), ops.drop(2)), out)
            }

            val end = if (undecodable == null) listOf("finish:2", "write", "close") else listOf("close")
            assertEquals(listOf("create") + expected + end, document.events, "$undecodable")
            assertEquals(1 to 0, images.maxLive to images.live, "$undecodable")
            undecodable?.let { assertIs<PdfImageBridgeException>(result.exceptionOrNull()) } ?: result.getOrThrow()
        }
    }

    private fun program(vararg pages: List<PdfDrawOp>) = PdfRenderProgram(
        PdfDocumentIdentity("inspection-1", Audience.TENANT, "hash", "fingerprint"),
        PdfExportQuality.MEDIUM,
        pages.mapIndexed { index, ops -> PdfPageProgram(index + 1, ops) },
    )
}

/** Records each platform call; a call named in [failing] throws once recorded. Only [caller] may be written to. */
private class FakeDocument(private val failing: Set<String>, private val caller: OutputStream) : PdfExecutionDocument {
    val events = mutableListOf<String>()
    val drawn = mutableListOf<PdfDrawOp>()
    var drawer: (PdfDrawOp) -> Unit = {}

    private fun record(event: String) {
        events += event
        if (event in failing) throw IllegalStateException(event)
    }

    fun create() = also { record("create") }

    override fun startPage(number: Int, widthPt: Int, heightPt: Int): PdfExecutionPage {
        record("start:$number:${widthPt}x$heightPt")
        return object : PdfExecutionPage {
            override fun draw(op: PdfDrawOp) {
                drawn += op
                record("draw:$number")
                drawer(op)
            }

            override fun finish() = record("finish:$number")
        }
    }

    override fun writeTo(out: OutputStream) = record(if (out === caller) "write" else "write:foreign")

    override fun close() = record("close")
}

/** Fake native pictures behind the real bridge: [live] counts decoded pictures not yet recycled. */
private class FakeImages(private val events: MutableList<in String>, private val undecodable: String? = null) :
    PdfImagePort<String, FakeImages.Picture> {
    var live = 0
    var maxLive = 0

    inner class Picture(val id: String) : PdfDecodedImage {
        override val width = 40
        override val height = 30
        override fun recycle() {
            live--
            events += "recycle:$id"
        }
    }

    override fun openSource(photoId: String) = photoId.also { events += "open:$it" }
    override fun closeSource(source: String) { events += "close:$source" }
    override fun readBounds(source: String) = PdfSourcePixels(400, 300)
    override fun decode(source: String, sampleSize: Int) = if (source == undecodable) null else Picture(source).also {
        maxLive = maxOf(maxLive, ++live)
    }
    override fun draw(image: Picture, sourceRect: PdfPixelRect, destination: PdfPointRect) {
        events += "picture:${image.id}"
    }
}
