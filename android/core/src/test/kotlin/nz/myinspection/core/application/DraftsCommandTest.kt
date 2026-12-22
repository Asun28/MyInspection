package nz.myinspection.core.application

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.capture.storedPhotoPolicy
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The draft commands of the assembly on real SQLite: start, find, count, discard and restore, and the gate. */
class DraftsCommandTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var template: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val ready = ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, uuid)
        assembly = assertIs<AssemblyResult.Ready>(ready).assembly
        db = assembly.database
        template = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun start(property: String, policy: ItemPhotoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM) =
        assembly.drafts().start("ROUTINE", property, null, template, NOW, policy)

    private fun inspectionRows() =
        driver.executeQuery(null, "SELECT count(*) FROM inspection", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    @Test fun `a start stores the given photo policy, and a second start of the property writes no row`() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val started = assertIs<DraftStart.Started>(start(property)).inspectionId
        assertEquals(ItemPhotoPolicy.EVERY_RATED_ITEM, storedPhotoPolicy(db, started))
        assertEquals(DraftStart.Exists, start(property))
        assertEquals(1L, inspectionRows())
        val other = assertIs<DraftStart.Started>(start(DbTestFixtures.insertProperty(db, uuid), ItemPhotoPolicy.ADVERSE_ONLY))
        assertEquals(ItemPhotoPolicy.ADVERSE_ONLY, storedPhotoPolicy(db, other.inspectionId))
    }

    @Test fun `a start runs through the one DraftDiscard of the assembly and ends the Undo window of its property`() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val held = assembly.draftDiscard // read once: a new instance for each access would leave this window open
        val token = held.discard(assertIs<DraftStart.Started>(start(property)).inspectionId)!!
        val second = assertIs<DraftStart.Started>(start(property)).inspectionId
        // With the second draft gone, the SQL guard of restore no longer refuses, so only the ended window does.
        driver.execute(null, "UPDATE inspection SET deleted_at = $NOW WHERE id = '$second'", 0)
        assertEquals(RestoreResult.WINDOW_ENDED, held.restore(token))
    }

    @Test fun `a retired assembly starts no draft`() {
        assembly.retire()
        assertEquals(DraftStart.Unavailable, start(DbTestFixtures.insertProperty(db, uuid)))
        assertEquals(0L, inspectionRows())
    }

    @Test fun `two service instances share one Undo window, find the draft, and count what the dialog states`() {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val id = assertIs<DraftStart.Started>(start(property)).inspectionId
        val kitchen = db.roomInstanceQueries.selectByInspection(id).executeAsList().first { it.room_key == "KITCHEN" }.id
        InspectionRepository(db, uuid, ClockMs { NOW }).setItemStatus(id, kitchen, "KIT-BENCH-01", "POOR", "cracked")
        CaptureTestFixtures.insertRoomPhoto(db, uuid, kitchen)
        assertEquals(DraftCounts(ratings = 1, photos = 1, notes = 1), assembly.drafts().counts(id))
        assertEquals(id, assembly.drafts().activeDraft(property))
        val token = assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(id)).token
        assertEquals(null, assembly.drafts().activeDraft(property))
        assertEquals(DiscardOutcome.NotDraft, assembly.drafts().discard(id))
        assertEquals(RestoreResult.RESTORED, assembly.drafts().restore(token))
        assertEquals(id, assembly.drafts().activeDraft(property))
    }

    @Test fun `a retired assembly neither discards nor restores`() {
        val kept = DbTestFixtures.insertProperty(db, uuid)
        val gone = DbTestFixtures.insertProperty(db, uuid)
        val keptId = assertIs<DraftStart.Started>(start(kept)).inspectionId
        val goneId = assertIs<DraftStart.Started>(start(gone)).inspectionId
        val token = assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(goneId)).token
        assembly.retire()
        assertEquals(DiscardOutcome.Unavailable, assembly.drafts().discard(keptId))
        assertEquals(keptId, assembly.drafts().activeDraft(kept))
        assertEquals(RestoreResult.WINDOW_ENDED, assembly.drafts().restore(token))
        assertEquals(null, assembly.drafts().activeDraft(gone))
    }

    private companion object { const val NOW = CaptureTestFixtures.NOW }
}
