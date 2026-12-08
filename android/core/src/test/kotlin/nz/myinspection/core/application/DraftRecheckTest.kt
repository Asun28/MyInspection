package nz.myinspection.core.application

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** recheckDraft on a real in-memory SQLite database with the full schema. */
class DraftRecheckTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var templateId: String
    private val uuid = Uuid7Generator()

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        templateId = DbTestFixtures.insertTemplateVersion(db, uuid)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun property() = DbTestFixtures.insertProperty(db, uuid)

    private fun tenancy(propertyId: String): String = uuid.next().also {
        db.tenancyQueries.insert(it, propertyId, NOW, null, null, null, null, NOW, NOW)
    }

    private fun draft(propertyId: String, tenancyId: String? = null) = DbTestFixtures.insertDraftInspection(
        db, uuid, propertyId, templateId, tenancyId,
    )

    private fun softDelete(table: String, id: String) =
        driver.execute(null, "UPDATE $table SET deleted_at = $NOW WHERE id = '$id'", 0)

    private fun scalar(sql: String): Long =
        driver.executeQuery(null, sql, { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    /** Row counts of the four tables the recheck reads, then the connection's total changed rows. */
    private fun snapshot() = listOf("inspection", "property", "tenancy", "room_instance")
        .map { scalar("SELECT COUNT(*) FROM $it") } + scalar("SELECT total_changes()")

    /** Runs the recheck inside a transaction, as a command does, and asserts that it wrote nothing. */
    private fun recheck(inspectionId: String, roomInstanceId: String? = null): DraftRejection? {
        val before = snapshot()
        val result = db.transactionWithResult { recheckDraft(db, inspectionId, roomInstanceId) }
        assertEquals(before, snapshot(), "the recheck wrote to the database")
        return result
    }

    @Test
    fun `a room of an inspection on another property is not in the inspection`() {
        val inspection = draft(property())
        val foreignRoom = DbTestFixtures.insertRoomInstance(db, uuid, draft(property()))
        assertEquals(DraftRejection.ROOM_NOT_IN_INSPECTION, recheck(inspection, foreignRoom))
    }

    @Test
    fun `a soft-deleted property is inactive`() {
        val propertyId = property()
        val inspection = draft(propertyId)
        softDelete("property", propertyId)
        assertEquals(DraftRejection.PROPERTY_INACTIVE, recheck(inspection))
    }

    @Test
    fun `a tenancy of another property is a mismatch`() {
        val inspection = draft(property(), tenancy(property()))
        assertEquals(DraftRejection.TENANCY_MISMATCH, recheck(inspection))
    }

    @Test
    fun `an absent inspection is not found`() {
        assertEquals(DraftRejection.NOT_FOUND, recheck(uuid.next()))
    }

    @Test
    fun `a finalized inspection is rejected as finalized`() {
        val inspection = draft(property())
        db.inspectionQueries.finalizeIfDraft(finalized_at = NOW, data_hash = "hash", updated_at = NOW, id = inspection)
        assertEquals(DraftRejection.FINALIZED, recheck(inspection))
    }

    @Test
    fun `a soft-deleted tenancy is a mismatch`() {
        val propertyId = property()
        val tenancyId = tenancy(propertyId)
        val inspection = draft(propertyId, tenancyId)
        softDelete("tenancy", tenancyId)
        assertEquals(DraftRejection.TENANCY_MISMATCH, recheck(inspection))
    }

    @Test
    fun `a draft with an active property, its own tenancy and its own room passes`() {
        val propertyId = property()
        val inspection = draft(propertyId, tenancy(propertyId))
        val room = DbTestFixtures.insertRoomInstance(db, uuid, inspection)
        assertNull(recheck(inspection, room))
        assertNull(recheck(inspection))
    }
}
