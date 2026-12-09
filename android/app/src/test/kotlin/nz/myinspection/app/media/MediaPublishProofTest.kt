package nz.myinspection.app.media

import java.io.ByteArrayInputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.app.media.MediaTestDirs.Companion.OWN_PROPERTY
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.app.platform.SafeLogSink

/** Publish and rollback of [MediaFileStore] on a real temporary directory. */
class MediaPublishProofTest {
    private val relPath = "photos/$OWN_PROPERTY/i/p.jpg"

    private fun publish(root: File, text: String): File = MediaFileStore.copyInto(
        ByteArrayInputStream(text.toByteArray()), root, relPath, MediaFileStore::deleteIfPresent, SafeLog(SafeLogSink { }),
    )

    private fun names(dir: File): List<String> = dir.list().orEmpty().sorted()

    @Test
    fun `a repeated publish of the same bytes adopts the existing file and leaves no temporary file`() = MediaTestDirs.use { dirs ->
        val first = publish(dirs.root, "same")
        val second = publish(dirs.root, "same")

        assertEquals(first, second)
        assertEquals("same", second.readText())
        assertEquals(listOf("p.jpg"), names(second.parentFile))
    }

    @Test
    fun `a publish of different bytes throws, keeps the existing bytes and leaves no temporary file`() = MediaTestDirs.use { dirs ->
        val existing = publish(dirs.root, "original")

        assertFailsWith<IllegalStateException> { publish(dirs.root, "different") }

        assertEquals("original", existing.readText())
        assertEquals(listOf("p.jpg"), names(existing.parentFile))
    }

    @Test
    fun `a rollback removes the published file and keeps the neighbour file`() = MediaTestDirs.use { dirs ->
        val published = publish(dirs.root, "published")
        val neighbour = dirs.write("photos/$OWN_PROPERTY/i/n.jpg", "neighbour")

        assertTrue(MediaFileStore.discardIn(dirs.root).discard(relPath))

        assertFalse(published.exists())
        assertEquals("neighbour", neighbour.readText())
        assertEquals(listOf("n.jpg"), names(neighbour.parentFile))
    }
}
