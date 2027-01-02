package nz.myinspection.core.report.importing.commit

import kotlin.test.*
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.finalize.DbCompletenessChecker
import nz.myinspection.core.finalize.FinalizeInspectionUseCase
import nz.myinspection.core.finalize.FinalizeOutcome
import nz.myinspection.core.history.ComparePanes
import nz.myinspection.core.history.EarlierPane
import nz.myinspection.core.history.PaneOutcome

/** An imported draft on real SQLite: edited as any draft, finalized only through ordinary completeness, finalized history links unchanged. */
class ImportDraftHistoryTest {
    private lateinit var f: ImportCommitFixture
    @BeforeTest fun setUp() { f = ImportCommitFixture() }
    @AfterTest fun tearDown() = f.close()
    private val id = "inspection-import-1"
    private fun import() = ImportDraftWriter(f.db, f.uuid, { NOW }).write(f.plan(), ImportDraftIds(id, listOf("photo-import-1")))
    private fun finalize() = FinalizeInspectionUseCase(f.db, DbCompletenessChecker(f.db)) { NOW }.finalize(id)
    private fun row(inspectionId: String = id) = f.db.inspectionQueries.selectById(inspectionId).executeAsOne()

    /** Rates every target as GOOD through setItemStatus; the imported KIT-BENCH-01 changes from FAIR and gains a note. */
    private fun rateAll() {
        val rooms = f.db.roomInstanceQueries.selectByInspection(id).executeAsList().associate { it.room_key to it.id }
        val repository = InspectionRepository(f.db, f.uuid) { NOW }
        repository.setItemStatus(id, rooms.getValue("KITCHEN"), "KIT-BENCH-01", "GOOD", "Edited after import")
        repository.setItemStatus(id, rooms.getValue("KITCHEN"), "KIT-WALL-01", "GOOD", null)
        repository.setItemStatus(id, rooms.getValue("GENERAL"), "GEN-SUMMARY-01", "GOOD", null)
    }

    @Test fun `an imported draft is edited by setItemStatus and finalizes only after ordinary completeness passes`() {
        import()
        assertEquals(listOf<Any?>("DRAFT", null, null), row().let { listOf(it.status, it.finalized_at, it.data_hash) })
        val rejected = assertIs<FinalizeOutcome.RejectedIncomplete>(finalize())
        assertEquals(setOf("KIT-WALL-01", "GEN-SUMMARY-01"), rejected.result.itemsMissingStatus.map { it.stableId }.toSet())
        assertEquals(listOf<Any?>("DRAFT", null), row().let { listOf(it.status, it.finalized_at) })
        rateAll()
        val bench = f.db.inspectionItemQueries.selectByInspection(id).executeAsList().single { it.stable_id == "KIT-BENCH-01" }
        assertEquals(listOf<Any?>("GOOD", "Edited after import"), listOf(bench.status, bench.note))
        val finalized = assertIs<FinalizeOutcome.Finalized>(finalize())
        assertEquals(listOf<Any?>("FINALIZED", finalized.dataHash), row().let { listOf(it.status, it.data_hash) })
    }

    /** The one photo of the fixture plan is on KIT-BENCH-01, which is the ROOM_PANORAMA item of the kitchen here. */
    private fun importPanorama() {
        f.driver.execute(null, "UPDATE check_item_def SET photo_rule = 'ROOM_PANORAMA' WHERE stable_id = 'KIT-BENCH-01'", 0)
        import()
    }

    @Test fun `an imported photo on a ROOM_PANORAMA item is the room photo that finalize requires`() {
        importPanorama()
        rateAll()
        assertIs<FinalizeOutcome.Finalized>(finalize())
        val photo = f.db.photoQueries.selectById("photo-import-1").executeAsOne()
        assertEquals(listOf<Any?>(null, null, 1L), listOf(photo.inspection_item_id, photo.item_stable_id, photo.privacy_flag))
    }

    @Test fun `both compare panes of a later inspection name the imported photo of a ROOM_PANORAMA item`() {
        importPanorama()
        CaptureTestFixtures.finalize(f.db, id)
        val later = InspectionRepository(f.db, f.uuid) { NOW }.createInspection("ROUTINE", f.propertyId, f.tenancyId, f.templateId, NOW)
        val kitchen = f.db.roomInstanceQueries.selectByInspection(later.inspectionId).executeAsList().single { it.room_key == "KITCHEN" }.id
        val panes = ComparePanes(f.db) { true }
        val pane = EarlierPane(PaneOutcome.READY, "photo-import-1", f.db.photoQueries.selectById("photo-import-1").executeAsOne().rel_path, hasTenantBelongings = true)
        assertEquals(listOf(pane, pane), listOf(panes.pane(kitchen, null, id), panes.pane(kitchen, "KIT-BENCH-01", id)), "room pane, item pane")
    }

    @Test fun `import and finalize leave every finalized link and the tenancy baseline unchanged`() {
        val ingoingTemplate = DbTestFixtures.insertTemplateVersion(f.db, f.uuid, type = "INGOING")
        val ingoing = DbTestFixtures.insertDraftInspection(f.db, f.uuid, f.propertyId, ingoingTemplate, f.tenancyId, type = "INGOING")
        CaptureTestFixtures.finalize(f.db, ingoing)
        f.driver.execute(null, "UPDATE tenancy SET baseline_inspection_id = ? WHERE id = ?", 2) { bindString(0, ingoing); bindString(1, f.tenancyId) }
        val routine = DbTestFixtures.insertDraftInspection(f.db, f.uuid, f.propertyId, f.templateId, f.tenancyId, baselineInspectionId = ingoing)
        CaptureTestFixtures.finalize(f.db, routine)
        fun links() = f.db.inspectionQueries.selectActive().executeAsList().filter { it.finalized_at != null && it.id != id }
            .associate { it.id to (it.previous_inspection_id to it.baseline_inspection_id) } to
            f.db.tenancyQueries.selectActiveById(f.tenancyId).executeAsOne().baseline_inspection_id
        val before = mapOf(ingoing to (null to null), routine to (null to ingoing)) to ingoing
        assertEquals(before, links())
        import()
        assertEquals(before, links())
        assertEquals(routine to ingoing, row().let { it.previous_inspection_id to it.baseline_inspection_id })
        rateAll()
        assertIs<FinalizeOutcome.Finalized>(finalize())
        assertEquals(before, links())
    }
}
