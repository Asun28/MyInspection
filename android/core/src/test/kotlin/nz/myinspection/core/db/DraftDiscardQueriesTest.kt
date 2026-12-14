package nz.myinspection.core.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The draft discard queries on real SQLite (plans/capture-2.md, wave 3). */
class DraftDiscardQueriesTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var property: String
    private lateinit var template: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun draft(on: String = property, id: String = uuid.next()) =
        repo.createInspection("ROUTINE", on, null, template, NOW, inspectionId = id).inspectionId
    private fun finalized() = draft().also { CaptureTestFixtures.finalize(db, it) }
    private fun discardedFinalized() = draft().also { discard(it); CaptureTestFixtures.finalize(db, it) }
    private fun discard(id: String, at: Long? = NOW + 1) = db.inspectionQueries.discardDraft(deleted_at = at, id = id).value
    private fun restore(id: String, at: Long = NOW + 1) =
        db.inspectionQueries.restoreDiscardedDraft(updated_at = NOW + 2, id = id, deleted_at = at).value
    private fun drafts() = db.inspectionQueries.selectDraftByProperty(property).executeAsList().map { it.id }
    private fun discarded() = db.inspectionQueries.selectDiscardedDrafts().executeAsList().map { it.id to it.deleted_at }
    private fun clear(id: String) = db.tenancyQueries.clearDiscardedBaseline(updated_at = NOW, inspection_id = id).value
    private fun baseline(tenancy: String) = db.tenancyQueries.selectById(tenancy).executeAsOne().baseline_inspection_id

    @Test fun `discard soft-deletes an active draft only`() {
        val a = draft()
        val b = draft()
        val done = finalized()
        discardedFinalized()
        assertEquals(0L, discard(a, at = null))
        assertEquals(1L, discard(b, at = NOW + 2))
        assertEquals(1L, discard(a, at = NOW + 3))
        assertEquals(0L, discard(a))
        assertEquals(0L, discard(done))
        listOf("z", "y").forEach { assertEquals(1L, discard(draft(id = it), at = NOW + 3)) }
        assertEquals(emptyList(), drafts())
        assertEquals(listOf(b to NOW + 2, a to NOW + 3, "y" to NOW + 3, "z" to NOW + 3), discarded())
    }

    @Test fun `restore needs the discard time and a property without an active draft`() {
        val a = draft()
        discard(a)
        assertEquals(0L, restore(a, at = NOW + 9))
        val b = draft()
        assertEquals(0L, restore(a))
        discard(b, at = NOW + 3)
        finalized()
        draft(on = DbTestFixtures.insertProperty(db, uuid))
        assertEquals(0L, restore(discardedFinalized()))
        assertEquals(1L, restore(a))
        assertEquals(listOf(a), drafts())
        assertEquals(listOf(b), discarded().map { it.first })
    }

    @Test fun `a discarded Ingoing draft stops being the baseline of its tenancy`() {
        val tenancy = CaptureTestFixtures.insertTenancy(db, uuid, property)
        val ingoing = CaptureTestFixtures.insertRoutineTemplate(db, uuid, type = "INGOING", version = 2)
        val a = repo.createInspection("INGOING", property, tenancy, ingoing, NOW).inspectionId
        val gone = discardedFinalized()
        val other = CaptureTestFixtures.insertTenancy(db, uuid, property, baselineInspectionId = gone)
        discard(draft())
        assertEquals(a, baseline(tenancy))
        assertEquals(0L, clear(a))
        assertEquals(0L, clear(gone))
        discard(a)
        assertEquals(1L, clear(a))
        assertEquals(null, baseline(tenancy))
        assertEquals(gone, baseline(other))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
