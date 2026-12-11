package nz.myinspection.core.report.importing.commit

import java.io.File
import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.importing.docx.extract.ExtractedImage
import nz.myinspection.core.report.importing.plan.*
import nz.myinspection.core.report.importing.plan.ImportSourceCategory as Category

/** ImportMediaStaging in real temporary directories: bytes verified first, the marker before any other file, publish last. */
class ImportMediaStagingTest {
    private lateinit var f: ImportCommitFixture
    private lateinit var durableRoot: File
    private lateinit var markerDir: File
    private lateinit var mediaRoot: File
    private lateinit var inspectionId: String
    private lateinit var photoId: String
    @BeforeTest fun setUp() {
        f = ImportCommitFixture(); inspectionId = f.uuid.next(); photoId = f.uuid.next()
        durableRoot = createTempDirectory("import-root").toFile(); markerDir = File(durableRoot, "report-import")
        mediaRoot = createTempDirectory("import-media").toFile()
    }
    @AfterTest fun tearDown() { f.close(); durableRoot.deleteRecursively(); mediaRoot.deleteRecursively() }

    private fun markerNames() = markerDir.list()?.sorted().orEmpty()
    private fun mediaFiles() = mediaRoot.walk().filter { it.isFile }.toList()
    private fun markerLines() = File(markerDir, "$inspectionId.import").readLines()
    private val expectedMarker get() = listOf("MYINSPECTION-IMPORT-MARKER-1", f.propertyId, inspectionId, "a".repeat(64), photoId)
    /** Test publisher: creates the parent and moves without replace. */
    private fun publish(staged: File, root: File, relPath: String) {
        val target = File(root, relPath).toPath()
        Files.move(staged.toPath(), Files.createDirectories(target.parent).resolve(target.fileName))
    }
    /** Test encoder: one marker byte, then the source bytes. */
    private val encoder = ImportPhotoEncoder { source, output -> output.write(0x4D); output.write(source.readBytes()) }
    private fun staging(publisher: ImportPhotoPublisher) = ImportMediaStaging(markerDir, durableRoot, mediaRoot, encoder, publisher)
    private fun stage(publisher: ImportPhotoPublisher, imageBytes: (String) -> ByteArray? = f.imageBytes) =
        staging(publisher).stage(f.plan(), inspectionId, listOf(photoId), imageBytes)
    private fun photoBytes(id: String) = File(mediaRoot, "photos/${f.propertyId}/$inspectionId/$id.jpg").readBytes()

    @Test fun `the marker names every photo before the first publish, and each photo holds the encoder output`() {
        val seen = mutableListOf<Any>()
        stage({ staged, root, relPath ->
            if (seen.isEmpty()) seen.addAll(listOf(markerLines(), mediaFiles()))
            publish(staged, root, relPath)
        })
        assertEquals(listOf<Any>(expectedMarker, emptyList<File>()), seen)
        assertContentEquals(byteArrayOf(0x4D) + f.photoBytes, photoBytes(photoId))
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

    @Test fun `two photos read through one reused buffer each hold their own image`() {
        val images = listOf("first-image".toByteArray(), "other-image".toByteArray())
        val parts = listOf("word/media/p1.jpg", "word/media/p2.jpg")
        val manifest = pManifest(listOf(pItem("Bench", 1)),
            images = parts.zip(images) { part, bytes -> ExtractedImage(part, ContentHash.sha256Hex(bytes), 10, 10) })
        val rated = ImportReview.start(pInput(manifest, f.propertyId, f.tenancyId, binding = pBinding(f.templateId, f.templateHash)))
            .decide(pId(Category.ITEM), ImportDecision.Item(pBench, "FAIR"))
        val review = (0..1).fold(rated) { r, i -> r.decide(pId(Category.IMAGE, i), ImportDecision.Photo(pBench, ImportPrivacy.TENANT_BELONGINGS)) }
        val plan = ImportCommitPlan.create(review, ImportReviewPreview.capture(review), manifest, 4096)
        val buffer = ByteArray(images[0].size)
        val ids = listOf(photoId, f.uuid.next())
        staging(::publish).stage(plan, inspectionId, ids) { part -> images[parts.indexOf(part)].copyInto(buffer) }
        ids.forEachIndexed { i, id -> assertContentEquals(byteArrayOf(0x4D) + images[i], photoBytes(id)) }
    }

    @Test fun `a marker directory outside the durable root is refused`() {
        assertFailsWith<IllegalArgumentException> { ImportMediaStaging(markerDir, mediaRoot, mediaRoot, encoder, ::publish) }
    }
}
