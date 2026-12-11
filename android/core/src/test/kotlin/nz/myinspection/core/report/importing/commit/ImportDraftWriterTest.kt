package nz.myinspection.core.report.importing.commit

import kotlin.test.*
import nz.myinspection.core.db.DbTestFixtures.NOW

/** ImportDraftWriter on real SQLite: one transaction writes the draft, its rated item, photo rows and receipt, or nothing. */
class ImportDraftWriterTest {
    private lateinit var f: ImportCommitFixture
    @BeforeTest fun setUp() { f = ImportCommitFixture() }
    @AfterTest fun tearDown() = f.close()
    private val ids = ImportDraftIds("inspection-import-1", listOf("photo-import-1"))
    private fun writer(beforeReceipt: () -> Unit = {}) = ImportDraftWriter(f.db, f.uuid, { NOW }, beforeReceipt)

    @Test fun `write creates a routine draft with the rated item, the imported photo row and the receipt`() {
        val plan = f.plan(sourceByteSize = 4096)
        writer().write(plan, ids)
        val inspection = f.db.inspectionQueries.selectById(ids.inspectionId).executeAsOne()
        assertEquals(listOf("ROUTINE", "DRAFT", null, f.propertyId, f.tenancyId, f.templateId, 1788825600000L), listOf(inspection.type,
            inspection.status, inspection.finalized_at, inspection.property_id, inspection.tenancy_id, inspection.template_version_id, inspection.scheduled_at))
        val rooms = f.db.roomInstanceQueries.selectByInspection(ids.inspectionId).executeAsList()
        assertEquals(setOf("KITCHEN" to 1L, "GENERAL" to 1L), rooms.map { it.room_key to it.instance_no }.toSet())
        val kitchen = rooms.single { it.room_key == "KITCHEN" }.id
        val item = f.db.inspectionItemQueries.selectByInspection(ids.inspectionId).executeAsList().single()
        assertEquals(listOf("KIT-BENCH-01", "FAIR", kitchen), listOf(item.stable_id, item.status, item.room_instance_id))
        val photo = f.db.photoQueries.selectById("photo-import-1").executeAsOne()
        assertEquals(listOf<Any?>(item.id, kitchen,"photos/${f.propertyId}/${ids.inspectionId}/photo-import-1.jpg",
            f.manifest.images[0].sha256, "IMPORTED", 1L, null), listOf(photo.inspection_item_id, photo.room_instance_id,
            photo.rel_path, photo.content_hash, photo.source, photo.privacy_flag, photo.exif_time_ms))
        val receipt = f.db.reportInterchangeQueries.selectImportReceiptByInspection(ids.inspectionId).executeAsOne()
        assertEquals(listOf<Any?>("a".repeat(64), 4096L, "DOCX-EXTRACT-1", f.manifest.normalizedDigest, "2026-09-08", plan.receipt.canonicalJson,
            plan.receipt.sha256), listOf(receipt.source_sha256, receipt.source_byte_size, receipt.extractor_version, receipt.manifest_sha256,
            receipt.source_date, receipt.mapping_receipt_json, receipt.mapping_sha256))
    }

    @Test fun `a failure after the photo rows and before the receipt leaves no row of the attempt`() {
        val failure = IllegalStateException("injected before the receipt")
        assertSame(failure, assertFailsWith<IllegalStateException> {
            writer { assertEquals(1L, f.count("photo")); throw failure }.write(f.plan(), ids)
        })
        assertNull(f.db.inspectionQueries.selectById(ids.inspectionId).executeAsOneOrNull())
        assertEquals(listOf(0L, 0L, 0L, 0L), listOf("room_instance", "inspection_item", "photo", "report_import_receipt").map(f::count))
    }

    @Test fun `a receipt of the same source written after planning makes write throw SOURCE_ALREADY_IMPORTED and write nothing`() {
        val plan = f.plan()
        f.db.reportInterchangeQueries.insertImportReceipt("other-inspection", "a".repeat(64), 1, "DOCX-EXTRACT-1", "f".repeat(64),
            "2026-09-08", "{}", "e".repeat(64), NOW)
        val rejected = assertFailsWith<ImportLiveRejected> { writer().write(plan, ids) }
        assertEquals(ImportLiveRejection.SOURCE_ALREADY_IMPORTED, rejected.code)
        assertNull(f.db.inspectionQueries.selectById(ids.inspectionId).executeAsOneOrNull())
        assertEquals(listOf(0L, 0L, 1L), listOf("room_instance", "photo", "report_import_receipt").map(f::count))
    }

    @Test fun `ids that do not name one photo per plan photo are refused before any write`() {
        assertFailsWith<IllegalArgumentException> { writer().write(f.plan(), ImportDraftIds(ids.inspectionId, emptyList())) }
        assertEquals(0L, f.count("inspection"))
    }
}
