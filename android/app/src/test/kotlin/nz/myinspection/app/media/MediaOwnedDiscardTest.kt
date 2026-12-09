package nz.myinspection.app.media

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.app.media.MediaTestDirs.Companion.OTHER_PROPERTY
import nz.myinspection.app.media.MediaTestDirs.Companion.OWN_PROPERTY

class MediaOwnedDiscardTest {
    @Test
    fun `refuses a traversal, a photo-named directory, an unshaped path and a path outside the root`() = MediaTestDirs.use { dirs ->
        val otherPhoto = dirs.write("photos/$OTHER_PROPERTY/i/p.jpg", "other")
        val photoNamedDirectory = File(dirs.root, "photos/$OWN_PROPERTY/i/d.jpg").also { assertTrue(it.mkdirs()) }
        val unshaped = dirs.write("notes/p.txt", "note")
        val outside = File(dirs.container, "outside/p.jpg").also {
            assertTrue(it.parentFile.mkdirs())
            it.writeText("outside")
        }
        val discard = MediaFileStore.discardIn(dirs.root)

        val rows = mapOf(
            "traversal" to "photos/$OWN_PROPERTY/../$OTHER_PROPERTY/i/p.jpg",
            "photo-named directory" to "photos/$OWN_PROPERTY/i/d.jpg",
            "unshaped path" to "notes/p.txt",
        )
        assertEquals(rows.mapValues { false }, rows.mapValues { (_, relPath) -> discard.discard(relPath) })
        assertFalse(discard.discard("../outside/p.jpg"), "outside the root")

        assertEquals("other", otherPhoto.readText())
        assertTrue(photoNamedDirectory.isDirectory)
        assertEquals("note", unshaped.readText())
        assertEquals("outside", outside.readText())
    }

    @Test
    fun `deletes a regular photo file and treats the absent file as discarded`() = MediaTestDirs.use { dirs ->
        val photo = dirs.write("photos/$OWN_PROPERTY/i/p.jpg", "own")
        val discard = MediaFileStore.discardIn(dirs.root)

        assertTrue(discard.discard("photos/$OWN_PROPERTY/i/p.jpg"))
        assertFalse(photo.exists())
        assertTrue(discard.discard("photos/$OWN_PROPERTY/i/p.jpg"), "a second call on the absent path")
    }

    @Test
    fun `refuses a photo path whose parent is an alias of another property`() = MediaTestDirs.use { dirs ->
        val otherPhoto = dirs.write("photos/$OTHER_PROPERTY/i/p.jpg", "other")
        val ownProperty = File(dirs.root, "photos/$OWN_PROPERTY").also { assertTrue(it.mkdirs()) }
        dirs.alias(File(ownProperty, "i"), otherPhoto.parentFile)

        assertFalse(MediaFileStore.discardIn(dirs.root).discard("photos/$OWN_PROPERTY/i/p.jpg"))
        assertEquals("other", otherPhoto.readText())
    }
}
