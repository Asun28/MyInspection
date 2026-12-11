package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.importing.docx.extract.ExtractedImage
import nz.myinspection.core.report.importing.plan.*
import nz.myinspection.core.report.importing.plan.ImportSourceCategory as Category

/**
 * Shared fixture of the commit tests: real in-memory SQLite with a Routine v2 template that matches pBinding,
 * a property and its tenancy, and a plan builder over a READY review (Bench rated FAIR, one TENANT_BELONGINGS photo).
 */
internal class ImportCommitFixture : AutoCloseable {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
    val db = MyInspectionDatabase(driver)
    val uuid = Uuid7Generator()
    val templateHash = "c".repeat(64)
    val templateId: String = uuid.next().also { id ->
        db.templateVersionQueries.insert(id, "ROUTINE", 2, templateHash, NOW, NOW)
        CaptureTestFixtures.insertTemplateRoomDef(db, uuid, id, "KITCHEN", repeatable = false, sort = 0)
        CaptureTestFixtures.insertTemplateRoomDef(db, uuid, id, "GENERAL", repeatable = false, sort = 1)
        listOf("KIT-BENCH-01" to "KITCHEN", "KIT-WALL-01" to "KITCHEN", "GEN-SUMMARY-01" to "GENERAL")
            .forEachIndexed { sort, (stableId, room) ->
                CaptureTestFixtures.insertCheckItemDef(db, uuid, id, stableId, room, sort.toLong(), listOf("GOOD", "FAIR"))
            }
    }
    val propertyId = DbTestFixtures.insertProperty(db, uuid)
    val tenancyId = CaptureTestFixtures.insertTenancy(db, uuid, propertyId)
    val photoPart = "word/media/p1.jpg"
    val photoBytes = "imported-jpeg-bytes".toByteArray()
    /** The image source a commit stages from: the photo bytes for its part, null for any other part. */
    val imageBytes: (String) -> ByteArray? = { part -> photoBytes.copyOf().takeIf { part == photoPart } }

    fun plan(sourceSha256: String = "a".repeat(64), bindingHash: String = templateHash): ImportCommitPlan {
        val manifest = pManifest(items = listOf(pItem("Bench", 1)),
            images = listOf(ExtractedImage(photoPart, ContentHash.sha256Hex(photoBytes), 10, 10)))
        val input = pInput(manifest, propertyId, tenancyId, binding = pBinding(templateId, bindingHash), sha = sourceSha256)
        val review = ImportReview.start(input)
            .decide(pId(Category.ITEM), ImportDecision.Item(pBench, "FAIR"))
            .decide(pId(Category.IMAGE), ImportDecision.Photo(pBench, ImportPrivacy.TENANT_BELONGINGS))
        return ImportCommitPlan.create(review, ImportReviewPreview.capture(review), manifest, photoBytes.size.toLong())
    }

    override fun close() = driver.close()
}
