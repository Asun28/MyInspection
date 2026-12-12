package nz.myinspection.core.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** PastInspections on a real in-memory SQLite database built from the .sq schema. */
class PastInspectionsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var templateVersionId: String
    private val uuid = Uuid7Generator()

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        templateVersionId = DbTestFixtures.insertTemplateVersion(db, uuid)
    }

    @AfterTest
    fun tearDown() = driver.close()

    /** A null [finalizedAt] inserts a DRAFT row; otherwise a FINALIZED row with a data_hash. */
    private fun insert(id: String, propertyId: String, type: String, scheduledAt: Long, finalizedAt: Long?) {
        db.inspectionQueries.insert(
            id = id, type = type, property_id = propertyId, tenancy_id = null,
            template_version_id = templateVersionId, scheduled_at = scheduledAt,
            previous_inspection_id = null, baseline_inspection_id = null,
            status = if (finalizedAt == null) "DRAFT" else "FINALIZED",
            finalized_at = finalizedAt, data_hash = finalizedAt?.let { "hash-$id" },
            created_at = scheduledAt, updated_at = scheduledAt,
        )
    }

    @Test
    fun finalizedInspectionsComeNewestFirstWithTheirRowValues() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        insert("i-1", property, "ROUTINE", 1_000, 1_500)
        insert("i-3", property, "ROUTINE", 3_000, 3_500)
        insert("i-2", property, "EXIT", 2_000, 2_500)
        val expected = listOf(
            PastInspection("i-3", "ROUTINE", 3_000, 3_500),
            PastInspection("i-2", "EXIT", 2_000, 2_500),
            PastInspection("i-1", "ROUTINE", 1_000, 1_500),
        )
        assertEquals(expected, PastInspections(db).finalizedFor(property))
    }

    @Test
    fun sameScheduledAtComesInDescendingIdOrder() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        insert("i-a", property, "ROUTINE", 5_000, 5_100)
        insert("i-b", property, "ROUTINE", 5_000, 5_200)
        assertEquals(listOf("i-b", "i-a"), PastInspections(db).finalizedFor(property).map { it.inspectionId })
    }

    @Test
    fun draftsDeletedRowsAndOtherPropertiesAreAbsent() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val other = DbTestFixtures.insertProperty(db, uuid)
        insert("kept", property, "ROUTINE", 1_000, 1_500)
        insert("draft", property, "ROUTINE", 2_000, null)
        insert("deleted", property, "ROUTINE", 3_000, 3_500)
        insert("foreign", other, "ROUTINE", 4_000, 4_500)
        driver.execute(null, "UPDATE inspection SET deleted_at = 3600 WHERE id = 'deleted'", 0)
        assertEquals(listOf("kept"), PastInspections(db).finalizedFor(property).map { it.inspectionId })
        assertEquals(emptyList(), PastInspections(db).finalizedFor("no-such-property"))
    }

    @Test
    fun theResultCannotBeChanged() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        insert("i-1", property, "ROUTINE", 1_000, 1_500)
        insert("i-2", property, "ROUTINE", 2_000, 2_500)
        val result = PastInspections(db).finalizedFor(property)
        assertFailsWith<UnsupportedOperationException> { (result as MutableList<PastInspection>).add(result[0]) }
    }
}
