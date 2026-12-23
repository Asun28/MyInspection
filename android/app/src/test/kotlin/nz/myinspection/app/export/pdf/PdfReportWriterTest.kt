package nz.myinspection.app.export.pdf

import java.io.*
import kotlin.test.*
import nz.myinspection.core.model.*
import nz.myinspection.core.report.*
import nz.myinspection.core.report.content.ReportContentProjector
import nz.myinspection.core.report.pdf.*

/** PdfReportWriter over the real composer, program builder and executor, with a one-line measurer and a recording document. */
class PdfReportWriterTest {
    private val item = InspectionItemSnapshot("wall", "POOR", "a scratch", "DAMAGE")
    private val shown = PhotoSnapshot("h1", "CAMERA", null, true)
    private val hidden = PhotoSnapshot("h2", "CAMERA", null, true)
    private val report = ReportSnapshot(
        InspectionSnapshot("insp", "ROUTINE", null, 1, 2, null, null, PropertySnapshot("prop", "1 Test St", "RENTAL", false), null,
            TemplateSnapshot("tpl", "ROUTINE", 2, "th"), listOf(item), listOf(shown, hidden), emptyList()),
        null,
        listOf(ReportRoom("room", BilingualText("Lounge", "客厅"), listOf(ReportItem("item", item, BilingualText("Wall", "墙"))),
            listOf(ReportPhoto("p1", shown, false, "1.R.01", 5), ReportPhoto("p2", hidden, true, "1.R.02", 5)))),
        listOf("GOOD", "FAIR", "POOR", "NOT_APPLICABLE").map { StatusDefinition(it, BilingualText(it, it), BilingualText(it, it)) },
        remediations = listOf(ReportRemediation("item", Urgency.HIGH, BilingualText("REPAIR", "修"))),
    )
    private val measurer = TextMeasurer { text, language, style, _ ->
        val profile = ReportTypography.DEFAULT.profileFor(style)
        MeasuredText(listOf(text), profile.lineHeightMm,
            TextMetricSnapshot(style, language, ReportTypography.DEFAULT.roleFor(language), profile.fontSizePt, 8.0, -6.0, 2.0))
    }
    private val calls = mutableListOf<String>()

    /** Opens each picture before it counts as drawn, and writes the drawn texts. */
    private inner class Recording(val sourceOf: (String) -> InputStream) : PdfExecutionDocument {
        val drawn = StringBuilder()
        override fun startPage(number: Int, widthPt: Int, heightPt: Int) = object : PdfExecutionPage {
            override fun draw(op: PdfDrawOp) = when (op) {
                is PdfTextOp -> drawn.appendLine(op.text)
                is PdfImageOp -> drawn.appendLine("${sourceOf(op.placement.photoId).use { String(it.readBytes()) }} ${op.targetWidthPx} px")
            }.let {}
            override fun finish() = Unit
        }
        override fun writeTo(out: OutputStream) = out.write(drawn.toString().toByteArray())
        override fun close() { calls += "close" }
    }

    private inner class Out : ByteArrayOutputStream() { override fun close() { calls += "out closed" } }

    private fun write(audience: Audience, quality: PdfExportQuality, open: (String) -> InputStream) = Out().also { out ->
        val content = ReportContentProjector().project(report, audience)
        PdfReportWriter(measurer, ::Recording, open).write(content, quality, { "path/$it" }, out)
    }.toString()

    @Test
    fun `the file holds the projected content, and what the projection leaves out is neither opened nor drawn`() {
        calls.clear()
        val opened = mutableSetOf<String>()
        val open = { path: String -> opened += path; "PICTURE of $path".byteInputStream() }
        val tenant = write(Audience.TENANT, PdfExportQuality.LOW, open)
        assertTrue(listOf("1 Test St", "a scratch", "PICTURE of path/p1", "1.R.01").all { it in tenant }, tenant)
        assertEquals(emptyList(), listOf("DAMAGE", "REPAIR", "1.R.02").filter { it in tenant })
        val landlord = write(Audience.LANDLORD, PdfExportQuality.LOW, open)
        assertTrue(listOf("DAMAGE", "REPAIR").all { it in landlord }, landlord)
        assertNotEquals(tenant, write(Audience.TENANT, PdfExportQuality.HIGH, open), "the quality sets the pixels of a picture")
        assertEquals(setOf("path/p1"), opened)
        assertEquals(List(3) { "close" }, calls)
    }

    @Test
    fun `a photo that does not open fails the report before a byte is written`() {
        calls.clear()
        val out = Out()
        val content = ReportContentProjector().project(report, Audience.TENANT)
        val writer = PdfReportWriter(measurer, ::Recording) { throw FileNotFoundException(it) }
        assertFailsWith<FileNotFoundException> { writer.write(content, PdfExportQuality.LOW, { it }, out) }
        assertEquals(0 to listOf("close"), out.size() to calls.toList())
    }
}
