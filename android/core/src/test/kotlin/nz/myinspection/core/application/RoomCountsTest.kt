package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.application.RoomCountChange.*
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.db.*
import nz.myinspection.core.db.DbTestFixtures.NOW
import kotlin.test.*

/** The room counts of the assembly on real SQLite. */
class RoomCountsTest {
    private class Setup : AutoCloseable { // one for each test, because one instance of the test class runs all tests
        val ids = Uuid7Generator()
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        val assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, ids)).assembly
        val template = CaptureTestFixtures.insertRoutineTemplate(assembly.database, ids)
        val home = DbTestFixtures.insertProperty(assembly.database, ids)
        val other = DbTestFixtures.insertProperty(assembly.database, ids)
        val counts = assembly.roomCounts()
        fun start(property: String) =
            assertIs<DraftStart.Started>(assembly.drafts().start("ROUTINE", property, null, template, NOW, ItemPhotoPolicy.ADVERSE_ONLY)).inspectionId
        fun rooms(draft: String) = assembly.captureReads().draft(draft)!!.rooms.map { it.progress.displayLabel }
        override fun close() = driver.close()
    }
    private fun test(body: Setup.() -> Unit) = Setup().use(body)

    @Test fun `the next inspection gets the stored number of bedrooms, and another property keeps one`() = test {
        assertEquals(listOf(SAVED, SAVED, SAVED), listOf(3, 2, 2).map { counts.set(home, "BEDROOM", it) })
        assertEquals(listOf(listOf(RoomCount("BEDROOM", 2)), listOf(RoomCount("BEDROOM", 1))), listOf(home, other).map { counts.of(it, template) })
        assertEquals(listOf(listOf("KITCHEN", "BEDROOM 1", "BEDROOM 2"), listOf("KITCHEN", "BEDROOM")), listOf(home, other).map { rooms(start(it)) })
    }

    @Test fun `a draft and an open Undo of the property refuse a change, and a finished inspection does not`() = test {
        val draft = start(home)
        assertEquals(ACTIVE_DRAFT, counts.set(home, "BEDROOM", 2))
        val token = assertIs<DiscardOutcome.Discarded>(assembly.drafts().discard(draft)).token
        DraftDiscard::class.java.getDeclaredField("openedAt").apply { isAccessible = true }.setLong(assembly.draftDiscard, Long.MAX_VALUE / 2) // a slow machine cannot end the window
        assertEquals(listOf(UNDO_OPEN, SAVED), listOf(home, other).map { counts.set(it, "BEDROOM", 2) })
        assertEquals(1, counts.of(home, template).single().count)
        assertEquals(RestoreResult.RESTORED, assembly.drafts().restore(token))
        CaptureTestFixtures.finalize(assembly.database, draft)
        assertEquals(SAVED, counts.set(home, "BEDROOM", 2))
    }

    @Test fun `a wrong count, room, property or template throws, and a retired assembly writes nothing`() = test {
        for ((room, wrong) in listOf("BEDROOM" to 0, "BEDROOM" to 100, "KITCHEN" to 2)) assertFailsWith<IllegalArgumentException> { counts.set(home, room, wrong) }
        for (call in listOf({ counts.set("unknown", "BEDROOM", 2) }, { counts.of("unknown", template) }, { counts.of(home, "unknown") })) assertFails { call() }
        assembly.retire()
        assertEquals(UNAVAILABLE, counts.set(home, "BEDROOM", 2))
        assertEquals(listOf(RoomCount("BEDROOM", 1)), counts.of(home, template))
        driver.execute(null, "UPDATE template_room_def SET deleted_at = $NOW", 0)
        assertEquals(emptyList(), counts.of(home, template))
    }
}
