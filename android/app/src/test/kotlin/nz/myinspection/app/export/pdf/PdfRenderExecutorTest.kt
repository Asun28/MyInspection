package nz.myinspection.app.export.pdf

import java.io.OutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.ImagePurpose
import nz.myinspection.core.report.pdf.*

class PdfRenderExecutorTest {
    private val ops = listOf("a", "b", "c").map { PdfImageOp(PdfImagePlacement(it, ImagePurpose.INLINE, 4, 8, 12, 9), 9, 7) }
    private val program = PdfRenderProgram(
        PdfDocumentIdentity("inspection-1", Audience.TENANT, "hash", "fingerprint"),
        PdfExportQuality.MEDIUM,
        listOf(PdfPageProgram(1, ops.take(2)), PdfPageProgram(2, emptyList()), PdfPageProgram(3, ops.drop(2))),
    )
    private val run = listOf("create", "start:1:595x842", "draw:1", "draw:1", "finish:1", "start:2:595x842", "finish:2")
        .plus(listOf("start:3:595x842", "draw:3", "finish:3", "write", "close"))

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
}

/** Records each platform call; a call named in [failing] throws once recorded. Only [caller] may be written to. */
private class FakeDocument(private val failing: Set<String>, private val caller: OutputStream) : PdfExecutionDocument {
    val events = mutableListOf<String>()
    val drawn = mutableListOf<PdfDrawOp>()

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
            }

            override fun finish() = record("finish:$number")
        }
    }

    override fun writeTo(out: OutputStream) = record(if (out === caller) "write" else "write:foreign")

    override fun close() = record("close")
}
