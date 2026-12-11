package nz.myinspection.core.report.importing.commit

import kotlin.test.*
import org.testng.annotations.Test
import nz.myinspection.core.canon.sha256Hex
import nz.myinspection.core.report.importing.docx.extract.*
import nz.myinspection.core.report.importing.plan.*
import nz.myinspection.core.report.importing.plan.ImportSourceCategory as Category

class ImportCommitPlanTest {
    private val image = ExtractedImage("word/media/p1.jpg", sha256Hex("jpeg-bytes"), 10, 10)
    private val excluded = ExtractedImage("word/media/p2.jpg", "d".repeat(64), 10, 10)
    private val manifest = pManifest(items = listOf(pItem("Bench", 1)), images = listOf(image, excluded))
    private val base = arrayOf(
        pId(Category.ITEM) to ImportDecision.Item(pBench, "FAIR"),
        pId(Category.IMAGE) to ImportDecision.Photo(pBench, ImportPrivacy.TENANT_BELONGINGS),
        pId(Category.IMAGE, 1) to ImportDecision.Exclude(ImportExclusionReason.PRIVACY, ImportPrivacy.NO_TENANT_BELONGINGS),
    )

    private fun ready(vararg choices: Pair<ImportSourceId, ImportDecision>, source: DocxExtractionManifest = manifest): Pair<ImportReview, ImportReviewPreview> {
        val review = choices.fold(ImportReview.start(pInput(source))) { r, (id, choice) -> r.decide(id, choice) }
        return review to ImportReviewPreview.capture(review)
    }
    private fun plan(review: ImportReview, preview: ImportReviewPreview, source: DocxExtractionManifest = manifest, size: Long = 4096) =
        ImportCommitPlan.create(review, preview, source, size)
    private fun rejected(code: ImportCommitRejection, block: () -> Unit) =
        assertEquals(code, assertFailsWith<ImportCommitRejected> { block() }.code)

    @Test fun `a ready review yields its rated items and only the photos with a reviewed privacy decision`() {
        val (review, preview) = ready(*base)
        val plan = plan(review, preview)
        assertEquals(listOf(ImportCommitItem(pBench, "FAIR", null)), plan.items)
        assertEquals(listOf(ImportCommitPhoto(pBench, 1L, image.sha256, "word/media/p1.jpg")), plan.photos)
    }

    @Test fun `a review that is not ready or is newer than its preview is refused, and a ready plan carries the planner receipt`() {
        val blocked = ImportReview.start(pInput(manifest))
        rejected(ImportCommitRejection.NOT_READY) { plan(blocked, ImportReviewPreview.capture(blocked)) }
        val (review, preview) = ready(*base)
        val edited = review.replace(pId(Category.ITEM), ImportDecision.Item(pBench, "GOOD"))
        rejected(ImportCommitRejection.NOT_READY) { plan(edited, preview) }
        val plan = plan(review, preview)
        val receipt = ImportMappingReceipt.create(review, preview)
        assertEquals(receipt.canonicalJson, plan.receipt.canonicalJson)
        assertEquals(receipt.sha256, plan.receipt.sha256)
        assertEquals(listOf("a".repeat(64), "2026-09-08", "DOCX-EXTRACT-1", manifest.normalizedDigest),
            listOf(plan.sourceSha256, plan.reportDate, plan.extractorVersion, plan.manifestSha256))
    }

    @Test fun `another manifest and an empty source are refused`() {
        val (review, preview) = ready(*base)
        rejected(ImportCommitRejection.MANIFEST_MISMATCH) { plan(review, preview, pManifest()) }
        rejected(ImportCommitRejection.INVALID_SOURCE_SIZE) { plan(review, preview, size = 0) }
    }

    @Test fun `a note or a photo on an unrated target is refused`() {
        val notes = pManifest(items = listOf(pItem("Bench", 1)), images = listOf(image, excluded),
            fragments = listOf(ExtractedFragment(FragmentRole.NARRATIVE, pText(5, "Loose"))))
        val (noteReview, notePreview) = ready(*base, pId(Category.FRAGMENT) to ImportDecision.Note(pWall), source = notes)
        rejected(ImportCommitRejection.NOTE_WITHOUT_STATUS) { plan(noteReview, notePreview, notes) }
        val (photoReview, photoPreview) = ready(base[0], pId(Category.IMAGE) to ImportDecision.Photo(pWall, ImportPrivacy.NO_TENANT_BELONGINGS), base[2])
        rejected(ImportCommitRejection.PHOTO_TARGET_UNRATED) { plan(photoReview, photoPreview) }
    }

    @Test fun `callers cannot change the collections of a plan`() {
        val two = pManifest(items = listOf(pItem("Bench", 1), pItem("Wall", 4)), images = listOf(image, excluded))
        val (review, preview) = ready(*base, pId(Category.ITEM, 1) to ImportDecision.Item(pWall, "GOOD"), source = two)
        val plan = plan(review, preview, two)
        val items = listOf(ImportCommitItem(pBench, "FAIR", null), ImportCommitItem(pWall, "GOOD", null))
        val rooms = plan.rooms.toList()
        listOf(plan.items, plan.photos, plan.rooms).forEach { list ->
            assertFailsWith<UnsupportedOperationException> { @Suppress("UNCHECKED_CAST") (list as MutableList<Any?>).clear() }
        }
        assertFailsWith<UnsupportedOperationException> { (plan.suppressedStableIds as MutableSet<String>).add("X") }
        assertEquals(items, plan.items)
        assertEquals(1, plan.photos.size)
        assertEquals(rooms, plan.rooms)
        assertEquals(emptySet(), plan.suppressedStableIds)
    }
}
