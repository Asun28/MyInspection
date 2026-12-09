package nz.myinspection.app.media

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import nz.myinspection.app.media.MediaTestDirs.Companion.OTHER_PROPERTY
import nz.myinspection.app.media.MediaTestDirs.Companion.OWN_PROPERTY
import nz.myinspection.core.media.PhotoIngestPlan

class MediaReuseProbeTest {
    private val newPhoto = PhotoIngestPlan.WriteNewAsset("photos/$OWN_PROPERTY/i/new.jpg", HASH)

    private fun plan(root: File, candidate: String): PhotoIngestPlan =
        planPhotoAsset(root, OWN_PROPERTY, "i", "new", HASH, listOf(candidate))

    @Test
    fun `reuses an existing regular photo file of the property`() = MediaTestDirs.use { dirs ->
        dirs.write("photos/$OWN_PROPERTY/i/q.jpg", "own")

        assertEquals(
            PhotoIngestPlan.ReuseExistingAsset("photos/$OWN_PROPERTY/i/q.jpg", HASH),
            plan(dirs.root, "photos/$OWN_PROPERTY/i/q.jpg"),
        )
    }

    @Test
    fun `plans a new photo for another property, an absent path, a directory, a traversal and an unshaped path`() =
        MediaTestDirs.use { dirs ->
            dirs.write("photos/$OTHER_PROPERTY/i/q.jpg", "other")
            assertTrue(File(dirs.root, "photos/$OWN_PROPERTY/i/d.jpg").mkdirs())
            dirs.write("photos/$OWN_PROPERTY/notes/q.txt", "note")
            dirs.write("photos/q.jpg", "outside the property")

            val rows = mapOf(
                "another property" to "photos/$OTHER_PROPERTY/i/q.jpg",
                "absent own path" to "photos/$OWN_PROPERTY/i/absent.jpg",
                "photo-named directory" to "photos/$OWN_PROPERTY/i/d.jpg",
                "traversal" to "photos/$OWN_PROPERTY/../q.jpg",
                "unshaped path" to "photos/$OWN_PROPERTY/notes/q.txt",
            )
            assertEquals(rows.mapValues { newPhoto }, rows.mapValues { (_, candidate) -> plan(dirs.root, candidate) })
        }

    @Test
    fun `plans a new photo when the probe cannot read the candidate path`() = MediaTestDirs.use { dirs ->
        assertTrue(File(dirs.root, "photos/$OWN_PROPERTY").mkdirs())
        val rows = mapOf(
            "segment longer than a file name" to "photos/$OWN_PROPERTY/${"i".repeat(300)}/q.jpg",
            "NUL in a segment" to "photos/$OWN_PROPERTY/i/q\u0000.jpg",
        )
        assertEquals(rows.mapValues { newPhoto }, rows.mapValues { (_, candidate) -> plan(dirs.root, candidate) })
    }

    @Test
    fun `does not reuse a photo reached through a parent alias of another property`() = MediaTestDirs.use { dirs ->
        val otherPhoto = dirs.write("photos/$OTHER_PROPERTY/i/q.jpg", "other")
        val ownProperty = File(dirs.root, "photos/$OWN_PROPERTY").also { assertTrue(it.mkdirs()) }
        dirs.alias(File(ownProperty, "i"), otherPhoto.parentFile)

        assertEquals(newPhoto, plan(dirs.root, "photos/$OWN_PROPERTY/i/q.jpg"))
    }

    private companion object {
        const val HASH = "content-hash"
    }
}
