package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator

/** The photo step of the cleanup, through the one DraftDiscard and the write gate of the assembly, on real SQLite. */
class DiscardedDraftPhotosTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var ended: String
    private lateinit var open: String
    private val uuid = Uuid7Generator()

    /** Two discarded drafts with one photo each: the second discard ends the Undo window of the first. */
    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val ready = ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { CaptureTestFixtures.NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        val template = CaptureTestFixtures.insertRoutineTemplate(assembly.database, uuid)
        ended = discardedPhoto(template)
        open = discardedPhoto(template)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun discardedPhoto(template: String): String {
        val db = assembly.database
        val draft = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
            .createInspection("ROUTINE", DbTestFixtures.insertProperty(db, uuid), null, template, CaptureTestFixtures.NOW)
        val photo = CaptureTestFixtures.insertRoomPhoto(db, uuid, draft.roomInstanceIds[0])
        assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(draft.inspectionId))
        return photo
    }

    private fun active(photo: String) = assembly.database.photoQueries.selectById(photo).executeAsOne().deleted_at == null

    @Test fun `a run removes the photo of the ended window and keeps the photo of the open one`() {
        assertEquals(1, assembly.discardedDraftPhotos().removeEnded())
        assertEquals(listOf(false, true), listOf(active(ended), active(open)))
    }

    @Test fun `a retired assembly removes no photo`() {
        assembly.retire()
        assertEquals(0, assembly.discardedDraftPhotos().removeEnded())
        assertEquals(listOf(true, true), listOf(active(ended), active(open)))
    }
}
