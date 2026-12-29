package nz.myinspection.app.export.pdf

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.MeasuredText
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.TextLanguage
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.TextMetricSnapshot
import nz.myinspection.core.report.TextStyle
import nz.myinspection.core.report.pdf.PdfDrawOp
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfImageOp
import nz.myinspection.core.report.pdf.PdfSourcePixels

/**
 * The runner over synthetic rows that pass the real preflight, a fixed one-line measurer and a fake document. Fakes
 * attest nothing about the device: the real80 exports and manual checks are in docs/spike/PDF-DEVICE-ACCEPTANCE.md.
 */
class PdfDeviceAcceptanceTest {
    private val approvedManifest = "8721160680e73a2ce3570666ac416e31515bbd16fefb2a106e180790884ccad5"
    /** One test instance serves every method under TestNG, so [withInput] clears this first. */
    private val documents = mutableListOf<RecordingDocument>()

    @Test
    fun `runner exports LOW MEDIUM HIGH and EXTRA_HIGH in turn from one fixed input`() = withInput { input, out ->
        val records = runner().run(input, digestsOf(input), pixelsOf(input), out)
        assertEquals(listOf("LOW", "MEDIUM", "HIGH", "EXTRA_HIGH"), records.map { it.quality.name })
        assertEquals(4, documents.size, "one document per quality")
        records.forEachIndexed { index, record ->
            assertNull(record.failure)
            assertEquals(File(out, record.quality.storedValue + ".pdf"), record.pdf)
            assertEquals(ContentHash.sha256Hex(record.pdf.readBytes()), record.sha256)
            assertEquals(record.pdf.length(), record.bytes)
            assertEquals(record.programPages, record.pdfPages)
            assertEquals(160, record.imageOps, "80 inline and 80 appendix placements")
            assertEquals(160, documents[index].drawn.size)
            assertEquals(80, documents[index].drawn.toSet().size)
            assertEquals("fake", record.memory.method)
        }
    }

    @Test
    fun `runner refuses an incomplete fixture before any document starts`() = withInput { input, out ->
        val short = FixedReportInput(input.report, input.content, input.descriptors.drop(1))
        val refusal = assertFailsWith<FixtureRefusal> { runner().run(short, digestsOf(input), pixelsOf(input), out) }
        assertTrue(refusal.message!!.startsWith("[FIXTURE-RUNNER-INCOMPLETE]"), refusal.message)
        assertEquals(0, documents.size)
        assertEquals(0, out.listFiles()!!.size)
    }

    @Test
    fun `each label is checked against its own fixed value and a swapped pair is refused`() = withInput { input, out ->
        val good = digestsOf(input)
        val cases = listOf(
            "PROGRAM-DATA-HASH" to FixedDigests(good.semanticFingerprint, good.semanticFingerprint),
            "PROGRAM-FINGERPRINT" to FixedDigests(good.nativeDataHash, good.nativeDataHash),
            "PROGRAM-DATA-HASH" to FixedDigests(good.semanticFingerprint, good.nativeDataHash),
        )
        cases.forEach { (code, digests) ->
            val refusal = assertFailsWith<FixtureRefusal> { runner().run(input, digests, pixelsOf(input), out) }
            assertTrue(refusal.message!!.startsWith("[FIXTURE-$code]"), refusal.message)
        }
        assertEquals(0, documents.size)
    }

    @Test
    fun `a drawn footer that is not the fixed 12-character prefix is refused`() = withInput { input, out ->
        val clipped = TextMeasurer { text, language, style, _ ->
            measuredLine(if (language == TextLanguage.NEUTRAL && style == TextStyle.CAPTION) text.drop(1) else text, language, style)
        }
        val refusal = assertFailsWith<FixtureRefusal> { runner(clipped).run(input, digestsOf(input), pixelsOf(input), out) }
        assertTrue(refusal.message!!.startsWith("[FIXTURE-FOOTER]"), refusal.message)
        assertEquals(0, documents.size)
    }

    @Test
    fun `a photo whose bytes changed after preflight is refused before it is drawn`() = withInput { input, out ->
        val changed = input.descriptors[7]
        changed.file.appendBytes(byteArrayOf(1))
        val records = runner().run(input, digestsOf(input), pixelsOf(input), out)
        records.forEachIndexed { index, record ->
            assertTrue(record.failure!!.contains("[FIXTURE-SOURCE-DRIFT] ${changed.reference}"), record.failure)
            assertNull(record.sha256)
            assertTrue(changed.photoId !in documents[index].drawn)
            assertTrue(!record.pdf.exists())
        }
    }

    @Test
    fun `acceptance stays open until four exports and every required manual check pass`() = withInput { input, out ->
        val records = runner().run(input, digestsOf(input), pixelsOf(input), out)
        val pass = PdfExportQuality.entries.associateWith { PdfManualCheck.entries.associateWith { true } }
        fun changed(quality: PdfExportQuality, check: PdfManualCheck, value: Boolean?) =
            pass + (quality to (pass.getValue(quality) - check + listOfNotNull(value?.let { check to it })))
        assertEquals(emptyList(), PdfDeviceAcceptance.openItems(records, pass))
        assertEquals(emptyList(), PdfDeviceAcceptance.openItems(records,
            changed(PdfExportQuality.LOW, PdfManualCheck.NAMEPLATE_READABLE, false)))
        assertEquals(emptyList(), PdfDeviceAcceptance.openItems(records,
            changed(PdfExportQuality.MEDIUM, PdfManualCheck.NAMEPLATE_READABLE, false)))
        val open = mapOf(
            "HIGH NAMEPLATE_READABLE is FAIL" to changed(PdfExportQuality.HIGH, PdfManualCheck.NAMEPLATE_READABLE, false),
            "EXTRA_HIGH NAMEPLATE_READABLE is FAIL" to changed(PdfExportQuality.EXTRA_HIGH, PdfManualCheck.NAMEPLATE_READABLE, false),
            "LOW CJK_COMPLETE is FAIL" to changed(PdfExportQuality.LOW, PdfManualCheck.CJK_COMPLETE, false),
            "MEDIUM NO_OOM is FAIL" to changed(PdfExportQuality.MEDIUM, PdfManualCheck.NO_OOM, false),
            "LOW APPENDIX_REFERENCES is FAIL" to changed(PdfExportQuality.LOW, PdfManualCheck.APPENDIX_REFERENCES, false),
            "HIGH CJK_COMPLETE has no conclusion" to changed(PdfExportQuality.HIGH, PdfManualCheck.CJK_COMPLETE, null),
        )
        open.forEach { (item, manual) -> assertEquals(listOf(item), PdfDeviceAcceptance.openItems(records, manual)) }
        assertEquals(listOf("EXTRA_HIGH has no device record"), PdfDeviceAcceptance.openItems(records.dropLast(1), pass))
        val failed = records.map { if (it.quality == PdfExportQuality.MEDIUM) it.copy(failure = "OOM", sha256 = null) else it }
        assertEquals(listOf("MEDIUM export failed: OOM"), PdfDeviceAcceptance.openItems(failed, pass))
        val short = records.map { if (it.quality == PdfExportQuality.HIGH) it.copy(pdfPages = it.programPages - 1) else it }
        assertEquals(1, PdfDeviceAcceptance.openItems(short, pass).size)
    }

    private fun runner(measurer: TextMeasurer = oneLine) = PdfDeviceAcceptanceRunner(
        measurer,
        { sourceOf -> RecordingDocument(sourceOf).also { documents += it } },
        { { PdfMemoryObservation("fake", 1, 1, 5, emptyMap()) } },
        { 0L },
        { pdf -> documents.last().pages.also { assertTrue(pdf.isFile) } },
    )

    private val oneLine = TextMeasurer { text, language, style, _ -> measuredLine(text, language, style) }

    private fun measuredLine(text: String, language: TextLanguage, style: TextStyle): MeasuredText {
        val profile = ReportTypography.DEFAULT.profileFor(style)
        val role = ReportTypography.DEFAULT.roleFor(language, style)
        return MeasuredText(listOf(text), profile.lineHeightMm, TextMetricSnapshot(style, language, role, profile.fontSizePt, 8.0, -6.0, 2.0))
    }

    private fun digestsOf(input: FixedReportInput) =
        FixedDigests(input.content.nativeIntegrity.dataHash, input.content.semanticFingerprint)

    private fun pixelsOf(input: FixedReportInput) = input.descriptors.associate { it.photoId to PdfSourcePixels(4000, 3000) }

    private fun withInput(block: (FixedReportInput, File) -> Unit) {
        documents.clear()
        val root = Files.createTempDirectory("real80-runner").toFile()
        try {
            val photos = File(root, "photos").apply { mkdirs() }
            val out = File(root, "out").apply { mkdirs() }
            val fixture = PdfFixtureManifest.preflight(approvedManifest, synthetic(photos), photos)
            block(PdfDeviceFixture.buildUnverified(fixture), out)
        } finally {
            root.deleteRecursively()
        }
    }

    /** 80 rows in the real category distribution over generated files; test input only, never device evidence. */
    private fun synthetic(root: File): FixtureManifest {
        val counts = mapOf("room_panorama" to 20, "low_light" to 20, "high_texture" to 21, "nameplate" to 19)
        val rows = counts.flatMap { (category, n) -> List(n) { category } }.mapIndexed { index, category ->
            val body = ByteArray(64 + index) { ((index * 7 + it) and 0xFF).toByte() }
            File(root, "syn-%03d.bin".format(index)).writeBytes(body)
            FixtureManifestRow("syn-%03d".format(index), category, "syn-%03d.bin".format(index), body.size.toLong(),
                ContentHash.sha256Hex(body), 4000, 3000, "CC0", "agent_visual_review_pass")
        }
        return FixtureManifest("myinspection-real80", "synthetic test rows", 80, counts, rows)
    }
}

/** Opens each picture through the runner's source before it counts as drawn; writes its page count as bytes. */
private class RecordingDocument(private val sourceOf: (String) -> InputStream) : PdfExecutionDocument {
    val drawn = mutableListOf<String>()
    var pages = 0

    override fun startPage(number: Int, widthPt: Int, heightPt: Int): PdfExecutionPage {
        pages++
        return object : PdfExecutionPage {
            override fun draw(op: PdfDrawOp) {
                if (op is PdfImageOp) sourceOf(op.placement.photoId).use { it.readBytes() }.also { drawn += op.placement.photoId }
            }
            override fun finish() = Unit
        }
    }

    override fun writeTo(out: OutputStream) = out.write("fake $pages ${drawn.size} ${drawn.hashCode()}".toByteArray())
    override fun close() = Unit
}
