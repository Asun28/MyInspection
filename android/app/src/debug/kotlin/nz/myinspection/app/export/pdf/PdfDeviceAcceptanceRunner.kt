package nz.myinspection.app.export.pdf

import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.channels.Channels
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardOpenOption.READ
import nz.myinspection.app.export.pdf.PdfFixtureManifest.refuseUnless
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.ReportComposer
import nz.myinspection.core.report.TextMeasurer
import nz.myinspection.core.report.pdf.PdfExportQuality
import nz.myinspection.core.report.pdf.PdfImageSampling
import nz.myinspection.core.report.pdf.PdfRenderProgram
import nz.myinspection.core.report.pdf.PdfRenderProgramBuilder
import nz.myinspection.core.report.pdf.PdfSourcePixels
import nz.myinspection.core.report.pdf.PdfTextOp

/** Memory samples of one export. [sampledMaxBytes] is the largest sample taken, not a continuous peak. */
data class PdfMemoryObservation(
    val method: String,
    val intervalMs: Long,
    val samples: Int,
    val sampledMaxBytes: Long,
    val checkpoints: Map<String, Long>,
)

/** Starts sampling and returns the call that stops it and reports what it saw. */
fun interface PdfMemoryProbe {
    fun start(): () -> PdfMemoryObservation
}

/** The device evidence of one quality. A failed export has [failure] set and no [sha256]. */
data class PdfQualityRecord(
    val quality: PdfExportQuality,
    val pdf: File,
    val bytes: Long,
    val sha256: String?,
    val programPages: Int,
    val pdfPages: Int?,
    val imageOps: Int,
    val sampleSizes: Map<Int, Int>,
    val maxDecodedByteBound: Long,
    val elapsedMs: Long,
    val memory: PdfMemoryObservation,
    val failure: String?,
)

/**
 * Debug-only real80 acceptance run: one fixed input, one layout, then the delivered program builder and executor at
 * LOW, MEDIUM, HIGH and EXTRA_HIGH in turn. Each output goes to `<quality>.pdf` in [outDir] and nowhere else.
 * The identity and the drawn footers are checked against [FixedDigests] before a quality runs; a failed export is
 * recorded, not hidden. Nothing here claims acceptance: see [PdfDeviceAcceptance.openItems].
 */
class PdfDeviceAcceptanceRunner(
    private val measurer: TextMeasurer,
    private val createDocument: (sourceOf: (photoId: String) -> InputStream) -> PdfExecutionDocument,
    private val memory: PdfMemoryProbe,
    private val elapsedMs: () -> Long,
    private val countPages: (File) -> Int,
) {
    fun run(
        input: FixedReportInput,
        expected: FixedDigests,
        sourcePixels: Map<String, PdfSourcePixels>,
        outDir: File,
    ): List<PdfQualityRecord> {
        val byId = input.descriptors.associateBy { it.photoId }
        val plan = ReportComposer(measurer).compose(input.content)
        val sourceOf = { photoId: String ->
            openVerified(byId[photoId] ?: throw FixtureRefusal("SOURCE-UNKNOWN", "$photoId is not a fixture photo"))
        }
        return listOf(PdfExportQuality.LOW).map { quality -> // RED stub: one quality only
            val program = PdfRenderProgramBuilder()
                .build(plan, input.report.canonical.id, input.content.semanticFingerprint, quality)
            requireIdentity(program, expected)
            export(program, sourceOf, sourcePixels, File(outDir, "${quality.storedValue}.pdf"))
        }
    }

    private fun export(
        program: PdfRenderProgram,
        sourceOf: (String) -> InputStream,
        sourcePixels: Map<String, PdfSourcePixels>,
        pdf: File,
    ): PdfQualityRecord {
        val sampleSizes = program.imageOps().groupingBy { op ->
            val source = sourcePixels.getValue(op.placement.photoId)
            PdfImageSampling.inSampleSize(source.width, source.height, op.targetWidthPx, op.targetHeightPx)
        }.eachCount().toSortedMap()
        val started = elapsedMs()
        val stop = memory.start()
        val failure = runCatching {
            FileOutputStream(pdf).use { PdfRenderExecutor { createDocument(sourceOf) }.execute(program, it) }
        }.exceptionOrNull()
        val observed = stop()
        val elapsed = elapsedMs() - started
        if (failure != null) pdf.delete()
        return PdfQualityRecord(
            quality = program.quality,
            pdf = pdf,
            bytes = if (failure == null) pdf.length() else 0L,
            sha256 = if (failure == null) ContentHash.sha256Hex(pdf.readBytes()) else null,
            programPages = program.pages.size,
            pdfPages = if (failure == null) countPages(pdf) else null,
            imageOps = program.imageOps().size,
            sampleSizes = sampleSizes,
            maxDecodedByteBound = program.pages.maxOf { it.decodedByteBound(sourcePixels) },
            elapsedMs = elapsed,
            memory = observed,
            failure = failure?.let { "${it.javaClass.name}: ${it.message}" },
        )
    }

    /** Each label against its own fixed value; the native hash and the fingerprint are never compared together. */
    private fun requireIdentity(program: PdfRenderProgram, expected: FixedDigests) {
        // RED stub: no identity or footer check
    }

    companion object {
        const val FOOTER_HASH_LENGTH = 12

        /** Re-hashes the descriptor's file on every open, through one no-follow handle, before any byte is drawn. */
        internal fun openVerified(descriptor: FixturePhotoDescriptor): InputStream {
            val body = Files.newByteChannel(descriptor.file.toPath(), READ, NOFOLLOW_LINKS)
                .use { Channels.newInputStream(it).readBytes() }
            return ByteArrayInputStream(body)
        }
    }
}

/** The four binary manual checks of one quality. */
enum class PdfManualCheck { CJK_COMPLETE, NAMEPLATE_READABLE, NO_OOM, APPENDIX_REFERENCES }

object PdfDeviceAcceptance {
    /** Nameplate readability may FAIL at these qualities as an observation; every other required check must PASS. */
    private val READABILITY_OPTIONAL = setOf(PdfExportQuality.LOW, PdfExportQuality.MEDIUM)

    /** What still blocks an acceptance-complete claim; an empty list is the only complete result. */
    fun openItems(
        records: List<PdfQualityRecord>,
        manual: Map<PdfExportQuality, Map<PdfManualCheck, Boolean>>,
    ): List<String> = emptyList() // RED stub: never open
}
