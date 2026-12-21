package nz.myinspection.app.export.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Debug
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.ReportTypography
import nz.myinspection.core.report.pdf.PdfSourcePixels
import org.json.JSONArray
import org.json.JSONObject

private val acceptanceRunning = AtomicBoolean(false)

/**
 * Debug launcher action of the real80 four-quality acceptance. It reads only the approved manifest and its named
 * photos under `<external files>/real80/`, writes only `<external files>/pdf-device-acceptance/`, and touches no
 * inspection, media record or receipt. Call on a worker thread. The result never claims acceptance: the manual
 * checks are recorded outside the app and judged by [PdfDeviceAcceptance.openItems].
 */
internal fun runPdfDeviceAcceptance(context: Context): String {
    check(Looper.myLooper() != Looper.getMainLooper()) { "PDF acceptance requires a worker thread" }
    if (!acceptanceRunning.compareAndSet(false, true)) return "PDF 验收正在运行。"
    try {
        val root = checkNotNull(context.getExternalFilesDir(null))
        val fixture = AndroidFixtureManifestReader.preflight(File(root, "real80"))
        val input = PdfDeviceFixture.build(fixture)
        val pixels = input.descriptors.associate { d ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(d.file.path, options)
            d.photoId to PdfSourcePixels(options.outWidth, options.outHeight)
        }
        val out = File(root, "pdf-device-acceptance").apply { check(isDirectory || mkdirs()) }
        val paints = PdfTextPaints(context.assets)
        val records = PdfDeviceAcceptanceRunner(
            PdfReportTextMeasurer(ReportTypography.DEFAULT, AndroidPdfFontMetricsPort(paints)),
            { sourceOf -> AndroidPdfExecutionDocument(paints, sourceOf) },
            ::sampleMemory,
            SystemClock::elapsedRealtime,
            ::countPages,
        ).run(input, PdfDeviceFixture.EXPECTED, pixels, out)
        val open = PdfDeviceAcceptance.openItems(records, emptyMap())
        val receipt = JSONObject()
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL} API ${Build.VERSION.SDK_INT}")
            .put("apkSha256", ContentHash.sha256Hex(File(context.applicationInfo.sourceDir).readBytes()))
            .put("manifestSha256", fixture.manifestSha256)
            .put("expectedNativeDataHash", PdfDeviceFixture.EXPECTED.nativeDataHash)
            .put("expectedSemanticFingerprint", PdfDeviceFixture.EXPECTED.semanticFingerprint)
            .put("records", JSONArray(records.map(::recordJson)))
            .put("openItems", JSONArray(open))
        val pending = File(out, "records.json.tmp")
        pending.writeText(receipt.toString(2))
        check(pending.renameTo(File(out, "records.json")))
        return records.joinToString("\n") { "${it.quality}: ${it.failure ?: "${it.pdfPages} 页 ${it.bytes} B"}" } +
            "\n未完成项 ${open.size}（人工检查须另行记录）"
    } finally {
        acceptanceRunning.set(false)
    }
}

private fun recordJson(r: PdfQualityRecord) = JSONObject()
    .put("quality", r.quality.name).put("inlineDpi", r.quality.inlineDpi).put("appendixDpi", r.quality.appendixDpi)
    .put("file", r.pdf.name).put("bytes", r.bytes).put("sha256", r.sha256 ?: JSONObject.NULL)
    .put("programPages", r.programPages).put("pdfPages", r.pdfPages ?: JSONObject.NULL).put("imageOps", r.imageOps)
    .put("sampleSizes", JSONObject(r.sampleSizes.mapKeys { it.key.toString() }))
    .put("maxDecodedByteBound", r.maxDecodedByteBound).put("elapsedMs", r.elapsedMs)
    .put("memoryMethod", r.memory.method).put("memoryIntervalMs", r.memory.intervalMs)
    .put("memorySamples", r.memory.samples).put("sampledMaxBytes", r.memory.sampledMaxBytes)
    .put("checkpoints", JSONObject(r.memory.checkpoints)).put("failure", r.failure ?: JSONObject.NULL)

private const val SAMPLE_INTERVAL_MS = 50L

private fun usedBytes() = Debug.getNativeHeapAllocatedSize() + Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }

/** Samples native heap plus Java heap in use every 50 ms on its own thread; PSS only at the two checkpoints. */
private fun sampleMemory(): () -> PdfMemoryObservation {
    val startPss = Debug.getPss() * 1024
    val max = AtomicLong(usedBytes())
    val samples = AtomicInteger(1)
    val running = AtomicBoolean(true)
    val sampler = Thread {
        while (running.get()) {
            max.accumulateAndGet(usedBytes(), { a, b -> maxOf(a, b) })
            samples.incrementAndGet()
            Thread.sleep(SAMPLE_INTERVAL_MS)
        }
    }.apply { start() }
    return {
        running.set(false)
        sampler.join()
        PdfMemoryObservation(
            "Debug.getNativeHeapAllocatedSize + Runtime used, sampled maximum (not a continuous peak)",
            SAMPLE_INTERVAL_MS, samples.incrementAndGet(), max.accumulateAndGet(usedBytes(), { a, b -> maxOf(a, b) }),
            mapOf("startPssBytes" to startPss, "endPssBytes" to Debug.getPss() * 1024),
        )
    }
}

private fun countPages(pdf: File): Int =
    PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { it.pageCount }
