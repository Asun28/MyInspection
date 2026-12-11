package nz.myinspection.app.media

import java.io.ByteArrayInputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import nz.myinspection.app.media.MediaTestDirs.Companion.OTHER_PROPERTY
import nz.myinspection.app.media.MediaTestDirs.Companion.OWN_PROPERTY
import nz.myinspection.app.platform.SafeLog
import nz.myinspection.app.platform.SafeLogSink
import nz.myinspection.core.media.StreamFileStager

/** Writes of [MediaFileStore] on a real temporary directory: a parent alias is refused, a plain path publishes. */
class MediaOwnedPublishTest {
    private val newPhoto = "photos/$OWN_PROPERTY/i/new.jpg"

    private fun copy(root: File, text: String): File = MediaFileStore.copyInto(
        ByteArrayInputStream(text.toByteArray()), root, newPhoto, MediaFileStore::deleteIfPresent, SafeLog(SafeLogSink { }),
    )

    /** Stages [text] outside the media root, so only the publish itself can write under it. */
    private fun publishStaged(dirs: MediaTestDirs, text: String): File {
        val staged = StreamFileStager.stage(File(dirs.container, "staging/new.jpg")) { it.write(text.toByteArray()) }
        return StreamFileStager.useAndDiscard(staged) { MediaFileStore.publishStaged(staged, dirs.root, newPhoto) }
    }

    @Test
    fun `resolve, copy and staged publish refuse a parent alias and write nothing in the other property`() = MediaTestDirs.use { dirs ->
        val otherPhoto = dirs.write("photos/$OTHER_PROPERTY/i/p.jpg", "other")
        val ownProperty = File(dirs.root, "photos/$OWN_PROPERTY").also { it.mkdirs() }
        dirs.alias(File(ownProperty, "i"), otherPhoto.parentFile)

        assertFailsWith<IllegalArgumentException>("resolve") { MediaFileStore.resolve(dirs.root, newPhoto) }
        assertFailsWith<IllegalArgumentException>("copyInto") { copy(dirs.root, "new") }
        assertFailsWith<IllegalArgumentException>("publishStaged") { publishStaged(dirs, "new") }

        assertEquals(listOf("p.jpg"), otherPhoto.parentFile.list().orEmpty().sorted())
        assertEquals("other", otherPhoto.readText())
    }

    @Test
    fun `a plain new photo path resolves under the root and publishes its bytes`() = MediaTestDirs.use { dirs ->
        val expected = File(dirs.root.canonicalFile, newPhoto).also { it.parentFile.mkdirs() }

        assertEquals(expected, MediaFileStore.resolve(dirs.root, newPhoto))
        assertEquals(expected, publishStaged(dirs, "staged"))
        assertEquals("staged", expected.readText())
    }
}
