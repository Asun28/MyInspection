package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.finalize.FinalizeTestFixtures
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/** The room save command on a real in-memory SQLite database, through the assembly. */
class RoomSaveUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var assembly: ApplicationAssembly
    private lateinit var inspection: String
    private lateinit var room: String
    private val uuid = Uuid7Generator()

    /** One draft with one bedroom; `wall.paint` allows the ROUTINE statuses, `door.lock` allows only GOOD. */
    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        val template = DbTestFixtures.insertTemplateVersion(db, uuid)
        FinalizeTestFixtures.insertCheckItemDef(db, uuid, template, "wall.paint", sort = 1)
        FinalizeTestFixtures.insertCheckItemDef(db, uuid, template, "door.lock", sort = 2, allowedStatusesOverride = listOf("GOOD"))
        inspection = DbTestFixtures.insertDraftInspection(db, uuid, DbTestFixtures.insertProperty(db, uuid), template)
        room = DbTestFixtures.insertRoomInstance(db, uuid, inspection)
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { db }, ClockMs { NOW }, uuid)).assembly
    }
    @AfterTest fun tearDown() = driver.close()

    private fun save(vararg answers: ItemAnswer) = assembly.roomSaver().save(RoomSave(inspection, room, answers.toList()))
    /** (stable id, status, note) of every inspection_item row of the inspection. */
    private fun rows() = db.inspectionItemQueries.selectByInspection(inspection).executeAsList()
        .map { Triple(it.stable_id, it.status, it.note) }.sortedBy { it.first }

    @Test
    fun `a save of two answers writes both and returns Saved`() {
        assertEquals(SaveOutcome.Saved, save(ItemAnswer("wall.paint", "FAIR", "scuff"), ItemAnswer("door.lock", "GOOD", null)))
        assertEquals(listOf(Triple("door.lock", "GOOD", null), Triple("wall.paint", "FAIR", "scuff")), rows())
    }

    @Test
    fun `a save on a finalized inspection is rejected and changes no row`() {
        DbTestFixtures.insertInspectionItem(db, uuid, inspection, room, stableId = "wall.paint", status = "GOOD")
        db.inspectionQueries.finalizeIfDraft(finalized_at = NOW, data_hash = "hash", updated_at = NOW, id = inspection)
        val before = db.inspectionItemQueries.selectByInspection(inspection).executeAsList()
        assertEquals(SaveOutcome.Rejected(SaveRejection.Draft(DraftRejection.FINALIZED)), save(ItemAnswer("wall.paint", "POOR", "x")))
        assertEquals(before, db.inspectionItemQueries.selectByInspection(inspection).executeAsList())
    }

    @Test
    fun `an invalid second answer is rejected and the first answer is not written`() {
        for (bad in listOf(ItemAnswer("door.lock", "POOR", null), ItemAnswer("no.such.item", "GOOD", null))) {
            assertEquals(SaveOutcome.Rejected(SaveRejection.InvalidAnswer), save(ItemAnswer("wall.paint", "FAIR", "scuff"), bad))
            assertEquals(emptyList(), rows())
        }
    }

    @Test
    fun `a retired assembly returns Unavailable and writes nothing`() {
        val saver = assembly.roomSaver()
        assembly.retire()
        assertEquals(SaveOutcome.Unavailable, saver.save(RoomSave(inspection, room, listOf(ItemAnswer("wall.paint", "GOOD", null)))))
        assertEquals(emptyList(), rows())
    }

    @Test
    fun `a room save needs at least one answer, one answer per stable id, and keeps its own copy`() {
        assertFailsWith<IllegalArgumentException> { RoomSave(inspection, room, emptyList()) }
        assertFailsWith<IllegalArgumentException> { RoomSave(inspection, room, List(2) { ItemAnswer("wall.paint", "GOOD", null) }) }
        val answers = mutableListOf(ItemAnswer("wall.paint", "GOOD", null), ItemAnswer("door.frame", "GOOD", null))
        val command = RoomSave(inspection, room, answers).also { answers.clear() }
        assertEquals(listOf("wall.paint", "door.frame"), command.answers.map { it.stableId })
        assertFailsWith<UnsupportedOperationException> { (command.answers as MutableList<*>).clear() }
    }

    @Test
    fun `a failure after the commit propagates and is not reported as a rejection`() {
        db.inspectionItemQueries.selectByInspection(inspection).addListener { throw IllegalStateException("listener") }
        assertFailsWith<IllegalStateException> { save(ItemAnswer("wall.paint", "GOOD", null)) }
        assertEquals(listOf(Triple("wall.paint", "GOOD", null)), rows())
    }
}
