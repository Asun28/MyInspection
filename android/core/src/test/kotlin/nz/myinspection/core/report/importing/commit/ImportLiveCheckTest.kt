package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.db.QueryResult
import kotlin.test.*
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.report.importing.commit.ImportLiveRejection as Code

/** recheckImportContext on real SQLite: each changed live fact returns its own code. */
class ImportLiveCheckTest {
    private lateinit var f: ImportCommitFixture
    @BeforeTest fun setUp() { f = ImportCommitFixture() }
    @AfterTest fun tearDown() = f.close()
    private fun sql(statement: String) = f.driver.execute(null, statement, 0)
    private fun softDelete(table: String, id: String) = sql("UPDATE $table SET deleted_at = $NOW WHERE id = '$id'")
    private fun totalChanges() = f.driver.executeQuery(null, "SELECT total_changes()", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value
    /** Runs the recheck inside a transaction, as the commit does, and asserts that it wrote nothing. */
    private fun recheck(plan: ImportCommitPlan = f.plan()): Code? {
        val before = totalChanges()
        return f.db.transactionWithResult { recheckImportContext(f.db, plan) }
            .also { assertEquals(before, totalChanges(), "the recheck wrote to the database") }
    }

    @Test fun `an unchanged context passes`() = assertNull(recheck())
    @Test fun `another template hash, an inactive tenancy and an inactive property are refused`() {
        assertEquals(Code.TEMPLATE_NOT_CURRENT, recheck(f.plan(bindingHash = "d".repeat(64))))
        softDelete("tenancy", f.tenancyId)
        assertEquals(Code.TENANCY_MISMATCH, recheck())
        softDelete("property", f.propertyId)
        assertEquals(Code.PROPERTY_INACTIVE, recheck())
    }
    @Test fun `a tenancy on another property is refused`() {
        sql("UPDATE tenancy SET property_id = '${DbTestFixtures.insertProperty(f.db, f.uuid)}' WHERE id = '${f.tenancyId}'")
        assertEquals(Code.TENANCY_MISMATCH, recheck())
    }
    @Test fun `a soft-deleted template is not current, also beside a new Routine v2 with the same hash`() {
        softDelete("template_version", f.templateId)
        assertEquals(Code.TEMPLATE_NOT_CURRENT, recheck())
        f.db.templateVersionQueries.insert(f.uuid.next(), "ROUTINE", 2, f.templateHash, NOW, NOW)
        assertEquals(Code.TEMPLATE_NOT_CURRENT, recheck())
    }
    @Test fun `a restored item passes and a newly suppressed item is refused`() {
        f.db.propertyItemOverrideQueries.insert(f.uuid.next(), f.propertyId, "GEN-SUMMARY-01", 0, NOW, NOW)
        assertNull(recheck())
        f.db.propertyItemOverrideQueries.insert(f.uuid.next(), f.propertyId, "KIT-WALL-01", 1, NOW, NOW)
        assertEquals(Code.SUPPRESSION_CHANGED, recheck())
    }
    @Test fun `a room plan with an added room is refused`() {
        CaptureTestFixtures.insertCheckItemDef(f.db, f.uuid, f.templateId, "BED-WALL-01", "BEDROOM", 3)
        assertEquals(Code.ROOM_PLAN_CHANGED, recheck())
    }
    @Test fun `a draft on the property is refused`() {
        DbTestFixtures.insertDraftInspection(f.db, f.uuid, f.propertyId, f.templateId, f.tenancyId)
        assertEquals(Code.ACTIVE_DRAFT, recheck())
    }
    @Test fun `an import receipt of another inspection with the same source digest is refused`() {
        f.db.reportInterchangeQueries.insertImportReceipt(f.uuid.next(), "a".repeat(64), 1, "DOCX-EXTRACT-1", "f".repeat(64), "2026-09-08", "{}", "e".repeat(64), NOW)
        assertNull(recheck(f.plan(sourceSha256 = "9".repeat(64))))
        assertEquals(Code.SOURCE_ALREADY_IMPORTED, recheck())
    }
}
