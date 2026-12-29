package nz.myinspection.app.export.pdf

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * [AndroidPdfFontMetricsPort] and [PdfTextPaints] are device code: Paint and Typeface do not run in a JVM test (L280),
 * so this test pins the reviewed source, as AndroidPdfImagePortTest does. The file must equal [REVIEWED_SOURCE]
 * exactly, CRLF line endings aside. It proves nothing about the bounds or widths Android returns.
 */
class AndroidPdfFontMetricsTest {
    @Test
    fun `the adapter source is exactly the reviewed Paint and Typeface binding`() {
        val relative = "src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt"
        val source = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
            .map { File(it, relative) }
            .firstOrNull { it.isFile }
            ?.readText(Charsets.UTF_8)
            ?: fail("cannot locate $relative from ${System.getProperty("user.dir")}")
        assertEquals(REVIEWED_SOURCE, source.replace("\r\n", "\n"))
    }
}

/** The reviewed AndroidPdfFontMetrics.kt, byte for byte (LF line endings). */
private const val REVIEWED_SOURCE = """package nz.myinspection.app.export.pdf

import android.content.res.AssetManager
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import nz.myinspection.core.report.TextFontRole

/**
 * The one font-role resolution that measurement and drawing share. LATIN_SANS is the platform sans-serif family, LATIN_BOLD is
 * its bold face and CJK_FALLBACK is the packaged asset [CJK_FALLBACK_ASSET], loaded once. A paint from [paint] carries the typeface
 * and the size in PDF points, where one canvas unit of a PdfDocument page is one point. No JVM test executes this
 * file (Paint and Typeface are device code, L280); AndroidPdfFontMetricsTest reads its source text.
 */
class PdfTextPaints(assets: AssetManager) {
    private val cjkFallback: Typeface = Typeface.createFromAsset(assets, CJK_FALLBACK_ASSET)

    fun typeface(role: TextFontRole): Typeface = when (role) {
        TextFontRole.LATIN_SANS -> Typeface.SANS_SERIF
        TextFontRole.LATIN_BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        TextFontRole.CJK_FALLBACK -> cjkFallback
    }

    fun paint(role: TextFontRole, fontSizePt: Double): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typeface(role)
        textSize = fontSizePt.toFloat()
        fontFeatureSettings = "'liga' 0" // a joined "fi" is one sign in the PDF, and a search for the word misses it
    }

    companion object {
        const val CJK_FALLBACK_ASSET = "fonts/DroidSansFallback.ttf"
    }
}

/** [PdfFontMetricsPort] over [Paint.breakText] and the integer [Paint.getTextBounds] of a [PdfTextPaints] paint. */
class AndroidPdfFontMetricsPort(private val paints: PdfTextPaints) : PdfFontMetricsPort {
    override fun fitCount(role: TextFontRole, fontSizePt: Double, text: String, maxWidthPt: Double): Int =
        paints.paint(role, fontSizePt).breakText(text, true, maxWidthPt.toFloat(), null)

    override fun glyphBounds(role: TextFontRole, fontSizePt: Double, line: String): PdfGlyphBounds? {
        val bounds = Rect()
        paints.paint(role, fontSizePt).getTextBounds(line, 0, line.length, bounds)
        return if (bounds.isEmpty) null else PdfGlyphBounds(bounds.top.toDouble(), bounds.bottom.toDouble())
    }
}
"""
