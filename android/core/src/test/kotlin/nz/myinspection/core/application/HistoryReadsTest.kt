package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.history.EarlierInspection
import nz.myinspection.core.history.EarlierPane
import nz.myinspection.core.history.EarlierRelation
import nz.myinspection.core.history.PaneOutcome
import nz.myinspection.core.history.PastInspection
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The history reads of the assembly on real SQLite: a finalized Routine with one kitchen photo, then a later draft of its property. */
class HistoryReadsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var property: String
    private lateinit var old: String
    private lateinit var photo: String
    private lateinit var draft: String
    private lateinit var kitchen: String

    @BeforeTest fun setUp() {
        val uuid = Uuid7Generator()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val ready = ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        val db = assembly.database
        val repo = InspectionRepository(db, uuid, ClockMs { NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        val template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        val finalized = repo.createInspection("ROUTINE", property, null, template, 1_000)
        old = finalized.inspectionId
        photo = CaptureTestFixtures.insertRoomPhoto(db, uuid, finalized.roomInstanceIds[0])
        CaptureTestFixtures.finalize(db, old)
        val later = repo.createInspection("ROUTINE", property, null, template, 2_000)
        draft = later.inspectionId
        kitchen = later.roomInstanceIds[0]
    }

    @AfterTest fun tearDown() = driver.close()

    @Test fun `a finalized Routine is the past inspection of its property and the previous inspection of a later draft`() {
        val history = assembly.history { true }
        assertEquals(listOf(PastInspection(old, "ROUTINE", 1_000, NOW)), history.pastInspections(property))
        assertEquals(listOf(EarlierInspection(old, "ROUTINE", 1_000, EarlierRelation.PREVIOUS)), history.earlierInspections(draft))
    }

    @Test fun `the pane names the earlier photo and reads READY or FAILED as the given port answers for its path`() {
        val path = "photos/$photo.jpg"
        val asked = mutableListOf<String>()
        fun pane(readable: Boolean, stableId: String? = null) =
            assembly.history { asked += it; readable }.pane(kitchen, stableId, old)
        assertEquals(EarlierPane(PaneOutcome.READY, photo, path), pane(readable = true))
        assertEquals(EarlierPane(PaneOutcome.FAILED, photo, path), pane(readable = false))
        assertEquals(listOf(path, path), asked)
        // The earlier inspection has no row and no photo of this item, so the room photo must not stand in for it.
        assertEquals(EarlierPane(PaneOutcome.NO_MATCH, null, null), pane(readable = true, stableId = "KIT-BENCH-01"))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
