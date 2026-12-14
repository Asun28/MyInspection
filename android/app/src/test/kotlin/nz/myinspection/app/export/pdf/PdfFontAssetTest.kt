package nz.myinspection.app.export.pdf

import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The packaged CJK fallback font has one source: the main asset set, which every build type packages at
 * assets/fonts/. A copy in another source set would be a second source that overrides main in that build type.
 */
class PdfFontAssetTest {
    private val app: File = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "src/main/kotlin/nz/myinspection/app").isDirectory }
        ?: fail("cannot locate the app module from ${System.getProperty("user.dir")}")

    @Test
    fun `the main asset set holds the font and its NOTICE with the registered SHA-256`() {
        assertEquals(FONT_SHA256, sha256(File(app, "src/main/assets/fonts/DroidSansFallback.ttf")))
        assertEquals(NOTICE_SHA256, sha256(File(app, "src/main/assets/fonts/NOTICE")))
    }

    @Test
    fun `no other source set of the app holds a fonts asset`() {
        val others = File(app, "src").listFiles().orEmpty().filter { it.name != "main" }
            .flatMap { File(it, "assets/fonts").listFiles().orEmpty().toList() }
        assertEquals(emptyList(), others.map { it.relativeTo(app).invariantSeparatorsPath })
    }

    private fun sha256(file: File): String {
        assertTrue(file.isFile, "missing $file")
        return MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
    }
}

private const val FONT_SHA256 = "21b96a0377f067833a93af3082eb28d4ffab7a8cd46bfd513286f1d64b7b0949"
private const val NOTICE_SHA256 = "92d336191c9ec51cc39f0b2fc44e5153f685c661c3d1e44e088fad4e68358ab2"
