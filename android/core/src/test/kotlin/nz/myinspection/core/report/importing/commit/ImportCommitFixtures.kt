package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.*
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.report.importing.docx.extract.ExtractedImage
import nz.myinspection.core.report.importing.plan.*
import nz.myinspection.core.report.importing.plan.ImportSourceCategory as Category

/** Commit test fixture: real SQLite, a Routine v2 template matching pBinding, a property, its tenancy and a READY plan builder. */
internal class ImportCommitFixture : AutoCloseable {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
    val db = MyInspectionDatabase(driver)
    val uuid = Uuid7Generator()
    val templateHash = "c".repeat(64)
    val templateId: String = uuid.next().also { id ->
        db.templateVersionQueries.insert(id, "ROUTINE", 2, templateHash, NOW, NOW)
        listOf("KITCHEN", "GENERAL").forEachIndexed { sort, room ->
            CaptureTestFixtures.insertTemplateRoomDef(db, uuid, id, room, repeatable = false, sort = sort.toLong())
        }
        listOf("KIT-BENCH-01" to "KITCHEN", "KIT-WALL-01" to "KITCHEN", "GEN-SUMMARY-01" to "GENERAL").forEachIndexed { sort, (stableId, room) ->
            CaptureTestFixtures.insertCheckItemDef(db, uuid, id, stableId, room, sort.toLong(), listOf("GOOD", "FAIR"))
        }
    }
    val propertyId = DbTestFixtures.insertProperty(db, uuid)
    val tenancyId = CaptureTestFixtures.insertTenancy(db, uuid, propertyId)
    val photoPart = "word/media/p1.jpg"
    val photoBytes = "imported-jpeg-bytes".toByteArray()
    /** The image source a commit stages from: a copy of the photo bytes for its part, null for any other part. */
    val imageBytes: (String) -> ByteArray? = { part -> photoBytes.copyOf().takeIf { part == photoPart } }
    val manifest = pManifest(listOf(pItem("Bench", 1)), images = listOf(ExtractedImage(photoPart, ContentHash.sha256Hex(photoBytes), 10, 10)))

    fun plan(sourceSha256: String = "a".repeat(64), bindingHash: String = templateHash, sourceByteSize: Long = photoBytes.size.toLong()): ImportCommitPlan {
        val review = ImportReview.start(pInput(manifest, propertyId, tenancyId, binding = pBinding(templateId, bindingHash), sha = sourceSha256))
            .decide(pId(Category.ITEM), ImportDecision.Item(pBench, "FAIR"))
            .decide(pId(Category.IMAGE), ImportDecision.Photo(pBench, ImportPrivacy.TENANT_BELONGINGS))
        return ImportCommitPlan.create(review, ImportReviewPreview.capture(review), manifest, sourceByteSize)
    }

    fun count(table: String): Long =
        driver.executeQuery(null, "SELECT count(*) FROM $table", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    override fun close() = driver.close()
}
