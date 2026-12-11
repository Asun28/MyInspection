package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.db.QueryResult
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import kotlin.test.*
import nz.myinspection.core.report.importing.commit.ImportLiveRejection as Code

/** recheckImportContext on real SQLite: each changed live fact returns its own code. */
class ImportLiveCheckTest {
    private lateinit var f: ImportCommitFixture

    @BeforeTest fun setUp() { f = ImportCommitFixture() }
    @AfterTest fun tearDown() = f.close()

    private fun softDelete(table: String, id: String) =
        f.driver.execute(null, "UPDATE $table SET deleted_at = $NOW WHERE id = '$id'", 0)
    private fun totalChanges(): Long =
        f.driver.executeQuery(null, "SELECT total_changes()", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    /** Runs the recheck inside a transaction, as the commit does, and asserts that it wrote nothing. */
    private fun recheck(plan: ImportCommitPlan = f.plan()): Code? {
        val before = totalChanges()
        val result = f.db.transactionWithResult { recheckImportContext(f.db, plan) }
        assertEquals(before, totalChanges(), "the recheck wrote to the database")
        return result
    }

    @Test fun `an unchanged context passes`() = assertNull(recheck())

    @Test fun `an inactive property or tenancy, a deleted template and another template hash are refused`() {
        val plan = f.plan()
        assertEquals(Code.TEMPLATE_NOT_CURRENT, recheck(f.plan(bindingHash = "d".repeat(64))))
        softDelete("tenancy", f.tenancyId)
        assertEquals(Code.TENANCY_MISMATCH, recheck(plan))
        softDelete("property", f.propertyId)
        assertEquals(Code.PROPERTY_INACTIVE, recheck(plan))
    }

    @Test fun `a soft-deleted template is not current`() {
        val plan = f.plan()
        softDelete("template_version", f.templateId)
        assertEquals(Code.TEMPLATE_NOT_CURRENT, recheck(plan))
    }

    @Test fun `a newly suppressed item is refused`() {
        f.db.propertyItemOverrideQueries.insert(f.uuid.next(), f.propertyId, "KIT-WALL-01", 1, NOW, NOW)
        assertEquals(Code.SUPPRESSION_CHANGED, recheck())
    }

    @Test fun `a room plan with an added room is refused`() {
        val plan = f.plan()
        CaptureTestFixtures.insertCheckItemDef(f.db, f.uuid, f.templateId, "BED-WALL-01", "BEDROOM", 3)
        assertEquals(Code.ROOM_PLAN_CHANGED, recheck(plan))
    }

    @Test fun `a draft on the property is refused`() {
        DbTestFixtures.insertDraftInspection(f.db, f.uuid, f.propertyId, f.templateId, f.tenancyId)
        assertEquals(Code.ACTIVE_DRAFT, recheck())
    }

    @Test fun `a source already imported for another inspection is refused`() {
        val plan = f.plan()
        f.db.reportInterchangeQueries.insertImportReceipt(f.uuid.next(), plan.sourceSha256, 1, "DOCX-EXTRACT-1",
            plan.manifestSha256, plan.reportDate, "{}", "e".repeat(64), NOW)
        assertEquals(Code.SOURCE_ALREADY_IMPORTED, recheck(plan))
    }
}
