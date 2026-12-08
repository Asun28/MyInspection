package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ApplicationAssemblyTest {
    private val calls = mutableListOf<String>()
    private val drivers = mutableListOf<JdbcSqliteDriver>()
    private val opened = mutableListOf<MyInspectionDatabase>()

    @AfterTest // TestNG keeps one instance for all methods, so each test starts from empty records.
    fun tearDown() { drivers.forEach { it.close() }; listOf(calls, drivers, opened).forEach { it.clear() } }

    private fun task(name: String, status: RecoveryStatus = RecoveryStatus.COMPLETED) = object : StartupRecoveryTask {
        override val name = name
        override fun run(): RecoveryStatus = status.also { calls += name }
    }

    private fun openDatabase() = MyInspectionDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { drivers += it })
        .also { calls += "open"; opened += it }

    private fun assemble(vararg tasks: StartupRecoveryTask) =
        ApplicationAssembly.assemble(tasks.toList(), ::openDatabase, ClockMs { 1_700_000_000_000L }, Uuid7Generator())

    @Test
    fun `every recovery task runs in order before the database opens once`() {
        val result = assertIs<AssemblyResult.Ready>(assemble(task("journal"), task("erase")))
        assertEquals(listOf("journal", "erase", "open"), calls)
        assertSame(opened.single(), result.assembly.database)
    }

    @Test
    fun `a task that is not completed yields maintenance with no database and no later task`() {
        for (status in listOf(RecoveryStatus.PENDING, RecoveryStatus.FAILED)) {
            calls.clear()
            val result = assemble(task("journal"), task("restore", status), task("erase"))
            assertEquals(AssemblyResult.Maintenance("restore", status), result)
            assertEquals(listOf("journal", "restore"), calls)
        }
    }

    @Test
    fun `a retired assembly refuses gated writes and a new assemble opens a new database`() {
        val first = assertIs<AssemblyResult.Ready>(assemble()).assembly
        assertEquals(GatedWrite.Done(1), first.gatedWrite { 1 })
        first.retire()
        var ran = false
        assertEquals(GatedWrite.Closed, first.gatedWrite { ran = true })
        assertFalse(ran)
        val second = assertIs<AssemblyResult.Ready>(assemble()).assembly
        assertNotSame(first.database, second.database)
        assertSame(opened.last(), second.database)
    }
}
