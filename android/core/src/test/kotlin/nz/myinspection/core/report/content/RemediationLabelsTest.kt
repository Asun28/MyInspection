package nz.myinspection.core.report.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import nz.myinspection.core.model.InspectionItemSnapshot
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.BilingualText
import nz.myinspection.core.report.FooterBlock
import nz.myinspection.core.report.RemediationBlock
import nz.myinspection.core.report.ReportComposer
import nz.myinspection.core.report.ReportItem
import nz.myinspection.core.report.ReportRemediation
import nz.myinspection.core.report.ReportRoom
import nz.myinspection.core.report.ReportSnapshot
import nz.myinspection.core.report.ReportTestFixtures
import nz.myinspection.core.report.Urgency
import nz.myinspection.core.report.html.ReportHtmlRenderer
import nz.myinspection.core.report.html.ReportImageSource
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfRenderProgramBuilder
import nz.myinspection.core.report.pdf.PdfTextOp

/** Issue 612: two bedrooms hold the same carpet item, so only the drawn room tells two remediations apart. */
class RemediationLabelsTest {
    private val composer = ReportComposer(ReportTestFixtures.measurer, ReportTestFixtures.typography)
    private val html = ReportHtmlRenderer(ReportImageSource { _, _ -> null })
    private val carpet = InspectionItemSnapshot("bedroom.carpet", "POOR", null, null)

    @Test
    fun `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats`() {
        val reports = listOf(1, 2).map { twoBedrooms(fix(it, "Replace carpet", "更换地毯")) }
        assertNotEquals(pdfTexts(reports[0]), pdfTexts(reports[1]))
        reports.forEachIndexed { index, report ->
            val n = index + 1
            assertEquals(listOf(listOf("Replace carpet", pdfLine(n), "HIGH")), remediationTexts(report))
            assertTrue(pdfLine(n) in pdfTexts(report), "no PdfTextOp draws the location")
            assertEquals(listOf(htmlLine(n)), htmlTargets(report))
            // The tenant reads no remediation, so neither tenant format may depend on one.
            assertEquals(tenant(report.copy(remediations = emptyList())), tenant(report))
        }
        val reversed = twoBedrooms(fix(2, "Fix two", "修二"), fix(1, "Fix one", "修一"))
        assertEquals(
            listOf(listOf("Fix two", pdfLine(2), "HIGH"), listOf("Fix one", pdfLine(1), "HIGH")),
            remediationTexts(reversed),
        )
        assertEquals(listOf(htmlLine(2), htmlLine(1)), htmlTargets(reversed))
    }

    @Test
    fun `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits`() {
        val room = BilingualText("Bedroom <2> & \"Annex\" " + "w".repeat(70), "卧室 <2> & " + "宽".repeat(70))
        // The text measures 61 lines of 4 mm, which fill the page under the closing title.
        val report = twoBedrooms(fix(2, "e".repeat(3_660), "修"), room2 = room)
        val plan = runCatching { composer.compose(report, Audience.LANDLORD) }
        assertTrue(plan.isSuccess, "the long remediation was refused: ${plan.exceptionOrNull()}")
        val blocks = plan.getOrThrow().pages.flatMap { it.blocks }
        assertEquals(2, blocks.count { it.content is RemediationBlock }, "the fixture must split the remediation block")
        assertTrue(blocks.all { it.content is FooterBlock || (it.yMm >= 15 && it.yMm + it.heightMm <= 272) })
        val drawn = remediationTexts(report).single()
        val location = drawn.subList(61, drawn.lastIndex)
        assertEquals("e".repeat(3_660), drawn.take(61).joinToString(""))
        assertEquals("${room.en} · Carpet / ${room.zh} · 地毯", location.joinToString(""))
        assertTrue(location.size > 1, "the long location did not wrap")
        pdfTexts(report) // the PDF program builder refuses a run that leaves its page
        val escaped = span(
            "Bedroom &lt;2&gt; &amp; \"Annex\" ${"w".repeat(70)} · Carpet",
            "卧室 &lt;2&gt; &amp; ${"宽".repeat(70)} · 地毯",
        )
        assertEquals(listOf(escaped), htmlTargets(report))
    }

    private fun fix(bedroom: Int, en: String, zh: String) =
        ReportRemediation("item-carpet-$bedroom", Urgency.HIGH, BilingualText(en, zh))

    private fun twoBedrooms(
        vararg fixes: ReportRemediation,
        room2: BilingualText = BilingualText("Bedroom 2", "卧室 2"),
    ): ReportSnapshot {
        val base = ReportTestFixtures.report(itemPhotos = emptyList(), roomPhotos = emptyList())
        val rooms = listOf(BilingualText("Bedroom 1", "卧室 1"), room2).mapIndexed { index, label ->
            val item = ReportItem("item-carpet-${index + 1}", carpet, BilingualText("Carpet", "地毯"))
            ReportRoom("room-bed-${index + 1}", label, listOf(item))
        }
        val canonical = base.canonical.copy(items = listOf(carpet, carpet), photos = emptyList())
        return base.copy(canonical = canonical, rooms = rooms, remediations = fixes.toList())
    }

    private fun pdfLine(n: Int) = "Bedroom $n · Carpet / 卧室 $n · 地毯"

    private fun htmlLine(n: Int) = span("Bedroom $n · Carpet", "卧室 $n · 地毯")

    /** The drawn text of each landlord remediation block, its chunks joined, in plan order. */
    private fun remediationTexts(report: ReportSnapshot): List<List<String>> =
        composer.compose(report, Audience.LANDLORD).pages.flatMap { it.blocks }
            .mapNotNull { it.content as? RemediationBlock }.groupBy { it.itemId }.values
            .map { chunks -> chunks.flatMap { chunk -> chunk.textRuns.map { it.text } } }

    private fun pdfTexts(report: ReportSnapshot, audience: Audience = Audience.LANDLORD): List<String> =
        PdfRenderProgramBuilder().build(composer.compose(report, audience), "insp-0001", "fp", PdfExportQuality.DEFAULT)
            .pages.flatMap { it.ops }.filterIsInstance<PdfTextOp>().map { it.text }

    private fun render(report: ReportSnapshot, audience: Audience) =
        html.render(ReportContentProjector().project(report, audience))

    private fun tenant(report: ReportSnapshot) = pdfTexts(report, Audience.TENANT) to render(report, Audience.TENANT)

    /** The first unclassed paragraph of each landlord remediation box, in document order. */
    private fun htmlTargets(report: ReportSnapshot): List<String> =
        Regex("<div class=\"remediation\">\n<p>(.*)</p>\n").findAll(render(report, Audience.LANDLORD))
            .map { it.groupValues[1] }.toList()

    private fun span(en: String, zh: String) =
        "<span class=\"text-en\" lang=\"en\">$en</span> <span class=\"text-zh\" lang=\"zh\">$zh</span>"
}
