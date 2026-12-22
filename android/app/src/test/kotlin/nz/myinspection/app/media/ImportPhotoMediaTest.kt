package nz.myinspection.app.media

import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import nz.myinspection.app.importing.ReportImportCommits
import nz.myinspection.app.platform.StorageLocation
import nz.myinspection.app.platform.StorageRoot
import nz.myinspection.core.media.PhotoQualityProfile

/** The import photo publisher and the committer factory, in real temporary directories. */
class ImportPhotoMediaTest {
    private val photo = "photos/own/new-inspection/p.jpg"

    /** Writes the staged JPEG that the committer hands over, in an attempt directory outside the media root. */
    private fun MediaTestDirs.staged(text: String): File =
        File(container, "parts/p.jpg-1.tmp").also { it.parentFile.mkdirs(); it.writeText(text) }

    private fun MediaTestDirs.parts(): List<String>? = File(container, "parts").list()?.sorted()

    @Test
    fun `publishes a staged photo into a new directory, discards its copy and never replaces other bytes`() = MediaTestDirs.use { dirs ->
        val target = File(dirs.root, photo)
        val synced = mutableListOf<File>()

        ImportPhotoPublishing.publish(dirs.staged("first"), dirs.root, photo) { synced += it.also { assertTrue(target.isFile) } }
        assertEquals(
            listOf("media/photos/own/new-inspection", "media/photos/own", "media/photos", "media", ""),
            synced.map { it.relativeTo(dirs.container.canonicalFile).invariantSeparatorsPath },
            "issue 704: after the move, each directory from the photo's parent up to the media root's parent is synced once",
        )
        assertEquals(listOf("p.jpg"), target.parentFile.list()?.toList())
        assertEquals("first", target.readText())
        assertEquals(listOf("p.jpg-1.tmp"), dirs.parts())

        assertFailsWith<IllegalStateException> { ImportPhotoPublishing.publish(dirs.staged("second"), dirs.root, photo) }
        assertEquals("first", target.readText())
        assertEquals(listOf("p.jpg-1.tmp"), dirs.parts())
    }

    @Test
    fun `issue 704 - a directory sync failure is thrown after the move and the copy is discarded`() = MediaTestDirs.use { dirs ->
        val failure = IOException("directory fsync failed")

        val thrown = assertFailsWith<IOException> { ImportPhotoPublishing.publish(dirs.staged("first"), dirs.root, photo) { throw failure } }
        assertSame(failure, thrown)
        assertEquals("first", File(dirs.root, photo).readText())
        assertEquals(listOf("p.jpg-1.tmp"), dirs.parts())
    }

    @Test
    fun `refuses a parent alias before it creates a directory or copies a byte`() = MediaTestDirs.use { dirs ->
        dirs.write("photos/other/i/p.jpg", "other")
        dirs.alias(File(dirs.root, "photos/own"), File(dirs.root, "photos/other"))

        assertFailsWith<IllegalArgumentException> { ImportPhotoPublishing.publish(dirs.staged("new"), dirs.root, photo) }
        assertEquals(listOf("i"), File(dirs.root, "photos/other").list()?.toList())
        assertEquals(listOf("p.jpg-1.tmp"), dirs.parts())
    }

    @Test
    fun `the factory keeps markers in the staging namespace, durable from the no-backup root, with the Android adapters`() = MediaTestDirs.use { dirs ->
        val noBackup = File(dirs.container, "no_backup")
        val staging = StorageLocation(StorageRoot.CredentialEncryptedNoBackup(noBackup), File(noBackup, "staging"))

        val parts = ReportImportCommits.parts(dirs.root, staging, PhotoQualityProfile.MEDIUM)

        assertEquals(dirs.root, parts.mediaRoot)
        assertEquals(File(noBackup, "staging/report-import"), parts.markerDir)
        assertEquals(noBackup, parts.durableRoot)
        assertIs<ImportPhotoJpegEncoder>(parts.encoder)
        assertSame(ImportPhotoPublishing, parts.publisher)
    }
}
