package nz.myinspection.app.media

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import nz.myinspection.app.media.MediaTestDirs.Companion.OTHER_PROPERTY
import nz.myinspection.app.media.MediaTestDirs.Companion.OWN_PROPERTY
import nz.myinspection.core.media.PhotoIngestPlan

/** The import identity is the SHA-256 of the original source bytes; the literals come from sha256sum and node crypto. */
class ImportIdentityTest {
    @Test
    fun `copySourceAndHash returns the digest of the source bytes and leaves those bytes in the scratch file`() =
        MediaTestDirs.use { dirs ->
            val scratch = File(dirs.container, "scratch")

            assertEquals(SOURCE_SHA256, copySource(scratch, "a.import.tmp", SOURCE))
            assertContentEquals(SOURCE, File(scratch, "a.import.tmp").readBytes())
        }

    @Test
    fun `a second import of the same source reuses the first asset only in the same property`() = MediaTestDirs.use { dirs ->
        val scratch = File(dirs.container, "scratch")
        val recorded = mutableMapOf<Pair<String, String>, List<String>>()
        fun plan(propertyId: String, photoId: String, hash: String): PhotoIngestPlan =
            planPhotoAsset(dirs.root, propertyId, "i", photoId, hash, recorded[propertyId to hash].orEmpty())

        val firstHash = copySource(scratch, "first.import.tmp", SOURCE)
        val first = plan(OWN_PROPERTY, "p1", firstHash)
        assertEquals(PhotoIngestPlan.WriteNewAsset("photos/$OWN_PROPERTY/i/p1.jpg", SOURCE_SHA256), first)
        dirs.write(first.relPath, "final JPEG bytes of any quality profile")
        recorded[OWN_PROPERTY to firstHash] = listOf(first.relPath)

        val secondHash = copySource(scratch, "second.import.tmp", SOURCE)
        assertEquals(firstHash, secondHash)
        assertEquals(PhotoIngestPlan.ReuseExistingAsset(first.relPath, SOURCE_SHA256), plan(OWN_PROPERTY, "p2", secondHash))
        assertEquals(
            PhotoIngestPlan.WriteNewAsset("photos/$OTHER_PROPERTY/i/p3.jpg", SOURCE_SHA256),
            plan(OTHER_PROPERTY, "p3", secondHash),
        )

        val otherHash = copySource(scratch, "other.import.tmp", OTHER_SOURCE)
        assertEquals(OTHER_SOURCE_SHA256, otherHash)
        assertEquals(PhotoIngestPlan.WriteNewAsset("photos/$OWN_PROPERTY/i/p4.jpg", OTHER_SOURCE_SHA256), plan(OWN_PROPERTY, "p4", otherHash))
    }

    private fun copySource(scratch: File, scratchRelPath: String, bytes: ByteArray): String =
        PhotoImportPipeline.copySourceAndHash(bytes.inputStream(), scratch, scratchRelPath)

    private companion object {
        val SOURCE = "original-import-source".toByteArray(Charsets.US_ASCII)
        val OTHER_SOURCE = "other-import-source".toByteArray(Charsets.US_ASCII)
        const val SOURCE_SHA256 = "5931e79c9a36e39f44806d8b1e472813b1d883f066ee5ce0df4e861e2c104c90"
        const val OTHER_SOURCE_SHA256 = "30c273537d3ccdf010c1cb4ae12178e2b6bfc891aad4e2783b5f571bc825856a"
    }
}
