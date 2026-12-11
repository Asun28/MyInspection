package nz.myinspection.core.report.importing.commit

import java.io.File
import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.test.*

/** ImportMediaStaging in real temporary directories: bytes verified first, the marker before any other file, publish last. */
class ImportMediaStagingTest {
    private lateinit var f: ImportCommitFixture
    private lateinit var markerDir: File
    private lateinit var mediaRoot: File
    private lateinit var inspectionId: String
    private lateinit var photoId: String
    @BeforeTest fun setUp() {
        f = ImportCommitFixture(); inspectionId = f.uuid.next(); photoId = f.uuid.next()
        markerDir = createTempDirectory("import-markers").toFile(); mediaRoot = createTempDirectory("import-media").toFile()
    }
    @AfterTest fun tearDown() { f.close(); markerDir.deleteRecursively(); mediaRoot.deleteRecursively() }

    private fun markerNames() = markerDir.list()?.sorted().orEmpty()
    private fun mediaFiles() = mediaRoot.walk().filter { it.isFile }.toList()
    private fun markerLines() = File(markerDir, "$inspectionId.import").readLines()
    private val expectedMarker get() = listOf("MYINSPECTION-IMPORT-MARKER-1", f.propertyId, inspectionId, "a".repeat(64), photoId)
    /** Test publisher: creates the parent and moves without replace. */
    private fun publish(staged: File, root: File, relPath: String) {
        val target = File(root, relPath).toPath()
        Files.move(staged.toPath(), Files.createDirectories(target.parent).resolve(target.fileName))
    }
    /** Stages with a test encoder that writes one marker byte, then the source bytes. */
    private fun stage(publisher: ImportPhotoPublisher, imageBytes: (String) -> ByteArray? = f.imageBytes) {
        val encoder = ImportPhotoEncoder { source, output -> output.write(0x4D); output.write(source.readBytes()) }
        ImportMediaStaging(markerDir, mediaRoot, encoder, publisher).stage(f.plan(), inspectionId, listOf(photoId), imageBytes)
    }

    @Test fun `the marker names every photo before the first publish, and each photo holds the encoder output`() {
        val seen = mutableListOf<Any>()
        stage({ staged, root, relPath ->
            if (seen.isEmpty()) seen.addAll(listOf(markerLines(), mediaFiles()))
            publish(staged, root, relPath)
        })
        assertEquals(listOf<Any>(expectedMarker, emptyList<File>()), seen)
        val photo = File(mediaRoot, "photos/${f.propertyId}/$inspectionId/$photoId.jpg")
        assertContentEquals(byteArrayOf(0x4D) + f.photoBytes, photo.readBytes())
        assertEquals(listOf("$inspectionId.import"), markerNames())
    }

    @Test fun `a failed publish keeps the marker and leaves no scratch, temporary or media file`() {
        assertFailsWith<IllegalStateException> { stage({ _, _, _ -> error("publish failed") }) }
        assertEquals(expectedMarker, markerLines())
        assertEquals(listOf("$inspectionId.import"), markerNames())
        assertEquals(emptyList(), mediaFiles())
    }

    @Test fun `absent or other bytes are refused before any file`() {
        mapOf<ImportCommitRejection, (String) -> ByteArray?>(
            ImportCommitRejection.IMAGE_MISSING to { null },
            ImportCommitRejection.IMAGE_DIGEST_MISMATCH to { "other-bytes".toByteArray() },
        ).forEach { (code, bytes) ->
            assertEquals(code, assertFailsWith<ImportCommitRejected> { stage(::publish, bytes) }.code)
            assertEquals(emptyList(), markerNames())
            assertEquals(emptyList(), mediaFiles())
        }
    }
}
