package nz.myinspection.app

import android.database.sqlite.*
import app.cash.sqldelight.db.SqlDriver
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.fail
import nz.myinspection.app.feature.backup.BackupRunRecordTest
import nz.myinspection.app.feature.restore.RestoreRunTest
import nz.myinspection.app.platform.composition.AppComposition
import nz.myinspection.app.platform.composition.CompositionResult
import nz.myinspection.core.application.ReportExports
import nz.myinspection.core.db.MyInspectionDatabase

/** The state that the root shows for each result of the composition. */
class AppRootTest {
    @Test
    fun `a pending recovery shows the maintenance state`() {
        assertEquals(RootState.Maintenance, rootStateOf(CompositionResult.Maintenance("restore-journal")))
    }

    /** Only an SQLite error is known to have deleted nothing. */
    @Test
    fun `each closed screen warns against clearing the data of the app`() {
        val keep = "Don’t clear the app’s data or uninstall the app: that deletes the records on this device."
        assertEquals("A recovery step has not finished. Your inspection records stay closed until it does. $keep", MAINTENANCE_TEXT)
        assertEquals("This error did not delete any records. $keep", NOT_OPENED_TEXT)
    }

    /** A composition that calls no database. */
    private fun ready(): CompositionResult.Ready {
        val driver = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, m, _ -> fail("ran ${m.name}") }
        return assertIs(AppComposition.compose(emptyList(),
            { MyInspectionDatabase(driver as SqlDriver) }, { null }, readable = { fail("a photo was read") }, exports = { ReportExports { _, _, _ -> fail("a report was exported") } }, backup = { BackupRunRecordTest.unused() }, restore = { RestoreRunTest.unused() }))
    }

    @Test
    fun `a ready composition shows the host with the services of that composition`() {
        val ready = ready()
        assertSame(ready.services, assertIs<RootState.Host>(rootStateOf(ready)).services)
    }

    @Test
    fun `an SQLite error shows that the records did not open, and the next attempt that opens shows the host`() {
        for (error in listOf(SQLiteDatabaseCorruptException(), SQLiteFullException(), SQLiteDiskIOException(),
            SQLiteCantOpenDatabaseException(), SQLiteException())) {
            assertEquals(RootState.NotOpened, openRoot { throw error }, "$error")
        }
        val ready = ready()
        assertSame(ready.services, assertIs<RootState.Host>(openRoot { ready }).services)
    }

    @Test
    fun `an error that is not from SQLite ends the attempt`() {
        for (error in listOf(IllegalStateException(), android.database.SQLException())) {
            assertSame(error, assertFailsWith<RuntimeException> { openRoot { throw error } })
        }
    }
}
