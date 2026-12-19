package nz.myinspection.core.capture

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.application.ApplicationAssembly
import nz.myinspection.core.application.AssemblyResult
import nz.myinspection.core.application.ItemAnswer
import nz.myinspection.core.application.RoomSave
import nz.myinspection.core.application.SaveOutcome
import nz.myinspection.core.application.roomSaver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.template.TemplateLoader
import nz.myinspection.core.template.TemplateStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Issue #606: a room save reads only the inspection_item rows of the answers it updates. */
class RoomLookupCostTest {
    @Test
    fun `a first Routine v2 save reads no inspection_item row and a GENERAL resave reads one per answer`() {
        val sqlite = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            MyInspectionDatabase.Schema.create(sqlite)
            var rows = 0
            // Counts the rows that each inspection_item query returns: a list counts its size, one row counts 1.
            val counting = object : SqlDriver by sqlite {
                override fun <R> executeQuery(
                    identifier: Int?, sql: String, mapper: (SqlCursor) -> QueryResult<R>, parameters: Int,
                    binders: (SqlPreparedStatement.() -> Unit)?,
                ): QueryResult<R> = sqlite.executeQuery(identifier, sql, mapper, parameters, binders).also {
                    if ("FROM inspection_item" in sql) {
                        rows += when (val value = it.value) { null -> 0; is List<*> -> value.size; else -> 1 }
                    }
                }
            }
            val db = MyInspectionDatabase(counting)
            val ids = Uuid7Generator()
            val clock = ClockMs { NOW }
            val template = checkNotNull(javaClass.getResourceAsStream("/routine-v2.json")).use { TemplateLoader.load(it) }
            val version = TemplateStore(db, ids, clock).persist(template)
            val inspection = InspectionRepository(db, ids, clock)
                .createInspection("ROUTINE", DbTestFixtures.insertProperty(db, ids), null, version, NOW).inspectionId
            val roomIds = db.roomInstanceQueries.selectByInspection(inspection).executeAsList().associate { it.room_key to it.id }
            val saves = db.checkItemDefQueries.selectByTemplateVersion(version).executeAsList().groupBy { it.room }
                .mapValues { (room, defs) -> RoomSave(inspection, roomIds.getValue(room), defs.map { ItemAnswer(it.stable_id, "GOOD", null) }) }
            val saver = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { db }, clock, ids)).assembly.roomSaver()
            assertEquals(92 to 18, saves.values.sumOf { it.answers.size } to saves.getValue("GENERAL").answers.size)

            rows = 0
            saves.values.forEach { assertEquals(SaveOutcome.Saved, saver.save(it)) }
            val firstSave = rows
            rows = 0
            assertEquals(SaveOutcome.Saved, saver.save(saves.getValue("GENERAL")))
            assertEquals(listOf(0, 18), listOf(firstSave, rows), "inspection_item rows read by the first save and the GENERAL resave")
        } finally {
            sqlite.close()
        }
    }
}
