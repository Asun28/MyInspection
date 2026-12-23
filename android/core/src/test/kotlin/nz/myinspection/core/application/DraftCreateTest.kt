package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** Draft creation under the discard lock: one draft per property, and a new draft of the property ends its Undo window. */
class DraftCreateTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var service: DraftDiscard
    private lateinit var property: String
    private lateinit var template: String
    private val clock = ClockMs { NOW }
    private val repo get() = InspectionRepository(db, uuid, clock)

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        service = DraftDiscard(db, clock, ClockMs { 0L }) // the monotonic clock stands still: every window stays inside its 6 s
        property = DbTestFixtures.insertProperty(db, uuid)
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun draft(of: String = property) = repo.createInspection("ROUTINE", of, null, template, NOW).inspectionId
    private fun drafts() = db.inspectionQueries.selectDraftByProperty(property).executeAsList().map { it.id }

    @Test fun `a new draft of the property ends its window, and a second draft of the property is refused`() {
        val token = service.discard(draft())!!
        val created = service.create(property) { draft() }
        assertEquals(null, service.create(property) { draft() })
        assertEquals(listOf(created), drafts())
        // With the new draft gone, the SQL guard of restore no longer refuses, so only the ended window does.
        driver.execute(null, "UPDATE inspection SET deleted_at = $NOW WHERE id = '$created'", 0)
        assertEquals(RestoreResult.WINDOW_ENDED, service.restore(token))
    }

    @Test fun `a draft of another property, a failed create and a create that saves no draft keep the window open`() {
        val token = service.discard(draft())!!
        val other = DbTestFixtures.insertProperty(db, uuid)
        service.create(other) { draft(other) }
        assertFails { service.create(property) { error("disk full") } }
        service.create(property) { "no draft saved" }
        assertEquals(RestoreResult.RESTORED, service.restore(token))
    }

    @Test fun `a restore that starts during a create of the property waits for it and then reads WINDOW_ENDED`() {
        val token = service.discard(draft())!!
        var result: RestoreResult? = null
        val restorer = thread(start = false) { result = service.restore(token) }
        service.create(property) {
            restorer.start()
            val until = System.nanoTime() + 5_000_000_000 // bounded waits: a regression fails the test and never hangs the worker
            while (restorer.isAlive && restorer.state != Thread.State.BLOCKED && System.nanoTime() < until) Thread.onSpinWait()
            draft()
        }
        restorer.join(5_000)
        assertEquals(RestoreResult.WINDOW_ENDED, result)
        assertEquals(1, drafts().size)
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
