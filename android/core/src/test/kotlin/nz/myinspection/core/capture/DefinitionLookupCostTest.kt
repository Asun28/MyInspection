package nz.myinspection.core.capture

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.application.ApplicationAssembly
import nz.myinspection.core.application.AssemblyResult
import nz.myinspection.core.application.ItemAnswer
import nz.myinspection.core.application.PhotoRunSave
import nz.myinspection.core.application.RoomSave
import nz.myinspection.core.application.SaveOutcome
import nz.myinspection.core.application.roomSaver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.history.ComparePanes
import nz.myinspection.core.history.PaneOutcome
import nz.myinspection.core.media.PhotoAssociationResult
import nz.myinspection.core.template.TemplateLoader
import nz.myinspection.core.template.TemplateStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/** Issue #705: a lookup of one item definition reads only the active row of that definition. */
class DefinitionLookupCostTest {
    @Test
    fun `on Routine v2 a photo run photo reads 2 definition rows, a pane 1, a save of all 92 answers 92 and a GENERAL resave 18`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { sqlite ->
            MyInspectionDatabase.Schema.create(sqlite)
            var rows = 0
            // Counts the rows that each check_item_def query returns: a list counts its size, one row counts 1.
            val counting = object : SqlDriver by sqlite {
                override fun <R> executeQuery(
                    identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                    binders: (SqlPreparedStatement.() -> Unit)?,
                ): QueryResult<R> = sqlite.executeQuery(identifier, sql, mapper, parameters, binders).also {
                    if ("FROM check_item_def" in sql) rows += when (val value = it.value) { null -> 0; is List<*> -> value.size; else -> 1 }
                }
            }
            val db = MyInspectionDatabase(counting)
            val ids = Uuid7Generator()
            val clock = ClockMs { NOW }
            val template = checkNotNull(javaClass.getResourceAsStream("/routine-v2.json")).use { TemplateLoader.load(it) }
            val version = TemplateStore(db, ids, clock).persist(template)
            val repository = InspectionRepository(db, ids, clock)
            val inspection = repository.createInspection("ROUTINE", DbTestFixtures.insertProperty(db, ids), null, version, NOW).inspectionId
            val roomIds = db.roomInstanceQueries.selectByInspection(inspection).executeAsList().associate { it.room_key to it.id }
            val saves = db.checkItemDefQueries.selectByTemplateVersion(version).executeAsList().groupBy { it.room }
                .mapValues { (room, defs) -> RoomSave(inspection, roomIds.getValue(room), defs.map { ItemAnswer(it.stable_id, "GOOD", null) }) }
            val general = saves.getValue("GENERAL")
            val saver = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { db }, clock, ids)).assembly.roomSaver()
            fun counted(block: () -> Unit): Int { rows = 0; block(); return rows }

            // The refused photo rolls the OK rating back, so LNG-WALL-01 is still unrated for the room saves.
            val runRows = counted {
                PhotoRunSave(db, repository).save(inspection, roomIds.getValue("LOUNGE"), "LNG-WALL-01", rateOk = true) {
                    PhotoAssociationResult.RejectedByGuard("photos/none.jpg", orphanedFileRemains = false)
                }
            }
            // The pane pairs the inspection with itself: the count needs a paired room, not an earlier inspection.
            val paneRows = counted { ComparePanes(db) { true }.pane(roomIds.getValue("GENERAL"), general.answers.first().stableId, inspection) }
            val allRows = counted { saves.values.forEach { assertEquals(SaveOutcome.Saved, saver.save(it)) } }
            val generalRows = counted { assertEquals(SaveOutcome.Saved, saver.save(general)) }
            assertEquals(listOf(18, 2, 1, 92, 18), listOf(general.answers.size, runRows, paneRows, allRows, generalRows),
                "GENERAL answers, then check_item_def rows read by a photo run photo, a pane, a save of all 92 answers and a GENERAL resave")
        }
    }

    @Test
    fun `each lookup finds only the active definition of the inspection's own template version and fails as on the base`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            MyInspectionDatabase.Schema.create(driver)
            val db = MyInspectionDatabase(driver)
            val ids = Uuid7Generator()
            val version = CaptureTestFixtures.insertRoutineTemplate(db, ids)
            CaptureTestFixtures.insertCheckItemDef(db, ids, DbTestFixtures.insertTemplateVersion(db, ids, version = 2), "KIT-OTHER-01", "KITCHEN", sort = 9)
            driver.execute(null, "UPDATE check_item_def SET deleted_at = $NOW WHERE stable_id IN ('KIT-BENCH-01', 'BED-WALL-01')", 0)
            CaptureTestFixtures.insertCheckItemDef(db, ids, version, "BED-WALL-01", "BEDROOM", sort = 3, allowedStatuses = listOf("POOR"))
            val repository = InspectionRepository(db, ids, ClockMs { NOW })
            val created = repository.createInspection("ROUTINE", DbTestFixtures.insertProperty(db, ids), null, version, NOW)
            val (kitchen, bedroom) = created.roomInstanceIds
            // A soft-deleted definition, a definition of another version and an unknown stable id read as not defined.
            for (stableId in listOf("KIT-BENCH-01", "KIT-OTHER-01", "KIT-NONE-01")) {
                assertFailsWith<IllegalStateException> { repository.setItemStatus(created.inspectionId, kitchen, stableId, "GOOD", null) }
            }
            assertFailsWith<NoSuchElementException> { PhotoRunSave(db, repository).save(created.inspectionId, kitchen, "KIT-BENCH-01", true) { error("not reached") } }
            assertEquals(PaneOutcome.NO_MATCH, ComparePanes(db) { true }.pane(kitchen, "KIT-NONE-01", created.inspectionId).outcome)
            // The active replacement of a soft-deleted definition decides the allowed statuses.
            assertFailsWith<IllegalArgumentException> { repository.setItemStatus(created.inspectionId, bedroom, "BED-WALL-01", "GOOD", null) }
            repository.setItemStatus(created.inspectionId, bedroom, "BED-WALL-01", "POOR", null)
            assertEquals("POOR", db.inspectionItemQueries.selectActiveByRoomAndStableId(created.inspectionId, bedroom, "BED-WALL-01").executeAsOne().status)
        }
    }
}
