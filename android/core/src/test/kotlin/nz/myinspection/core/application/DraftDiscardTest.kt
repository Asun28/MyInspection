package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Draft discard and its 6 s Undo window on real SQLite (context/DESIGN.md, draft discard contract and `undo-snackbar`). */
class DraftDiscardTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var service: DraftDiscard
    private lateinit var property: String
    private lateinit var template: String
    private val uuid = Uuid7Generator()
    private var now = CaptureTestFixtures.NOW
    private var elapsed = 0L
    private val clock = ClockMs { now }
    private val repo get() = InspectionRepository(db, uuid, clock)

    @BeforeTest fun setUp() {
        now = CaptureTestFixtures.NOW
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        service = DraftDiscard(db, clock, ClockMs { elapsed })
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun draft(of: String = property) = repo.createInspection("ROUTINE", of, null, template, now).inspectionId
    private fun drafts() = db.inspectionQueries.selectDraftByProperty(property).executeAsList().map { it.id }
    private fun baseline(tenancy: String) = db.tenancyQueries.selectById(tenancy).executeAsOne().baseline_inspection_id

    @Test fun `a failed discard changes nothing, undo inside 6 s restores the draft and its Ingoing baseline, and recheck finds no discarded draft`() {
        val tenancy = CaptureTestFixtures.insertTenancy(db, uuid, property)
        val a = repo.createInspection("INGOING", property, tenancy, CaptureTestFixtures.insertRoutineTemplate(db, uuid, type = "INGOING", version = 2), now).inspectionId
        driver.execute(null, "CREATE TRIGGER block AFTER UPDATE OF deleted_at ON inspection BEGIN UPDATE inspection SET id = 'moved' WHERE id = NEW.id; END", 0)
        assertFailsWith<Exception> { service.discard(a) } // the read of the discarded row finds no row
        driver.execute(null, "DROP TRIGGER block", 0)
        assertEquals(listOf(a), drafts())
        assertEquals(a, baseline(tenancy))
        val token = service.discard(a)!!
        assertEquals(emptyList(), drafts())
        assertEquals(null, baseline(tenancy))
        assertEquals(DraftRejection.NOT_FOUND, db.transactionWithResult<DraftRejection?> { recheckDraft(db, a, null) })
        now += 60_000
        elapsed += 5_999
        assertEquals(RestoreResult.RESTORED, service.restore(token))
        assertEquals(listOf(a), drafts())
        assertEquals(a, baseline(tenancy))
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(token))
    }

    @Test fun `the window ends after 6 s, at a later discard and in a new process, and a finalized inspection is not discarded`() {
        val first = service.discard(draft())!!
        val second = service.discard(draft(DbTestFixtures.insertProperty(db, uuid)))!!
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(first))
        assertEquals(RestoreResult.WINDOW_ENDED, DraftDiscard(db, clock, ClockMs { elapsed }).restore(second))
        assertEquals(RestoreResult.RESTORED, service.restore(second))
        val reused = draft()
        val once = service.discard(reused)!!
        assertEquals(RestoreResult.RESTORED, service.restore(once))
        val again = service.discard(reused)!!
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(once))
        val other = draft()
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(again)) // the property has another draft
        val late = service.discard(other)!!
        now -= 60_000
        elapsed += 6_000
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(late))
        elapsed -= 1
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(late))
        val finalized = draft().also { CaptureTestFixtures.finalize(db, it, now) }
        assertEquals(null, service.discard(finalized))
        assertEquals(listOf(finalized), db.inspectionQueries.selectFinalizedByProperty(property).executeAsList().map { it.id })
    }

    @Test fun `a database failure during restore is FAILED and keeps the window open`() {
        val token = service.discard(draft())!!
        driver.execute(null, "CREATE TRIGGER block BEFORE UPDATE ON inspection BEGIN SELECT RAISE(ABORT, 'blocked'); END", 0)
        assertEquals(RestoreResult.FAILED, service.restore(token))
        driver.execute(null, "DROP TRIGGER block", 0)
        assertEquals(RestoreResult.RESTORED, service.restore(token))
    }

    @Test fun `the rooms of a property change only when Undo cannot restore its draft`() {
        val token = service.discard(draft())!!
        elapsed += 5_999
        assertEquals(null, service.changeRooms(property) { "changed" })
        assertEquals("changed", service.changeRooms("another property") { "changed" })
        assertEquals(RestoreResult.RESTORED, service.restore(token))
        assertEquals("changed", service.changeRooms(property) { "changed" })
        val again = service.discard(token.inspectionId)!!
        elapsed += 6_000
        assertEquals("changed", service.changeRooms(property) { "changed" })
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(again))
        service.discard(draft()).also { draft() } // a report import saves its draft outside `create`, so the window stays open
        assertEquals("changed", service.changeRooms(property) { "changed" })
    }
}
