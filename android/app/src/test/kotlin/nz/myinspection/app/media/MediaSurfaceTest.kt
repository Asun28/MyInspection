package nz.myinspection.app.media

import java.io.File
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The reach of [MediaFileStore], decided on the compiled main classes of :app. Kotlin `internal` does not hide a member
 * from screens in the same module, so the class files show which classes reference it.
 */
class MediaSurfaceTest {
    /**
     * Class file path -> class file bytes as Latin-1 text (constant pool names). The code source of MediaFileStore is
     * the classes jar of :app in a Gradle run, or its classes directory.
     */
    private val mainClasses: Map<String, String> by lazy {
        val source = File(MediaFileStore::class.java.protectionDomain.codeSource.location.toURI())
        fun text(bytes: ByteArray) = bytes.toString(Charsets.ISO_8859_1)
        if (source.isDirectory) {
            source.walkTopDown().filter { it.isFile && it.extension == "class" }
                .associate { it.relativeTo(source).invariantSeparatorsPath to text(it.readBytes()) }
        } else {
            ZipFile(source).use { jar ->
                jar.entries().asSequence().filter { it.name.endsWith(".class") }
                    .associate { it.name to text(jar.getInputStream(it).use { input -> input.readBytes() }) }
            }
        }
    }

    private fun referencing(name: String): Set<String> = mainClasses.filterValues { name in it }.keys

    @Test
    fun `MediaFileStore has no Kotlin-public method with a plain store name`() {
        val plainNames = setOf("resolve", "copyInto", "deleteIfPresent", "discardIn", "photoAssetExists", "publishStaged")

        assertEquals(emptySet(), MediaFileStore::class.java.methods.map { it.name }.toSet() intersect plainNames)
    }

    @Test
    fun `no compiled main class outside the media package references MediaFileStore`() {
        val users = referencing("${MEDIA}MediaFileStore")

        assertTrue(mainClasses.size > 50, "read ${mainClasses.size} class files")
        assertTrue(users.any { it.startsWith("${MEDIA}CameraPhotoIngestPipeline") }, "users: $users")
        assertEquals(emptySet(), users.filterNot { it.startsWith(MEDIA) }.toSet())
    }

    @Test
    fun `only planPhotoAsset calls verifyReuseExists and both pipelines call planPhotoAsset`() {
        val outerClass = { path: String -> path.removeSuffix(".class").substringBefore('$') }

        assertEquals(setOf("${MEDIA}PhotoIngestOutcomeKt"), referencing("verifyReuseExists").map(outerClass).toSet())
        val planners = referencing("planPhotoAsset").map(outerClass).toSet()
        assertTrue(planners.containsAll(setOf("${MEDIA}CameraPhotoIngestPipeline", "${MEDIA}PhotoImportPipeline")), "$planners")
    }

    private companion object {
        const val MEDIA = "nz/myinspection/app/media/"
    }
}
