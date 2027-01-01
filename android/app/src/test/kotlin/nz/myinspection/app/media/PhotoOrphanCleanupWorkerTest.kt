package nz.myinspection.app.media

import app.cash.sqldelight.db.SqlDriver
import java.io.IOException
import java.lang.reflect.Proxy
import kotlin.test.*
import nz.myinspection.app.feature.backup.BackupRunRecordTest
import nz.myinspection.app.feature.restore.RestoreRunTest
import nz.myinspection.app.platform.composition.AppComposition
import nz.myinspection.core.application.*
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.PhotoOrphanCleanupDecision

class PhotoOrphanCleanupWorkerTest {
    @Test
    fun `a run cleans once on a Ready composition, and with recovery pending it opens no database, runs no cleanup step and retries`() {
        var opened = 0
        var cleaned = 0
        // One run on a composition with [recovery], on a database whose driver fails on any call.
        fun run(vararg recovery: StartupRecoveryTask) = PhotoOrphanCleanupWorker.execute(
            compose = { AppComposition.compose(recovery.toList(), {
                opened++
                MyInspectionDatabase(Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, m, _ ->
                    fail("SQL ran: ${m.name}") } as SqlDriver)
            }, TemplateAssetSource { null }, readable = { false }, exports = { ReportExports { _, _, _ -> fail("a report was exported") } }, backup = { BackupRunRecordTest.unused() }, restore = { RestoreRunTest.unused() }) },
            cleanup = { cleaned++; PhotoOrphanCleanupDecision.SUCCESS },
            retryable = { false },
        )
        val pending = object : StartupRecoveryTask {
            override val name = "restore-journal"
            override fun run() = RecoveryStatus.PENDING
        }
        val maintenance = run(pending)
        assertEquals(PhotoOrphanCleanupDecision.RETRY, maintenance.decision)
        assertIs<PhotoOrphanCleanupWorker.Companion.RecoveryPending>(maintenance.failure)
        assertEquals(0 to 0, opened to cleaned)
        assertEquals(PhotoOrphanCleanupDecision.SUCCESS, run().decision)
        assertEquals(1 to 1, opened to cleaned)
    }

    @Test
    fun `a failure to compose retries only when the retryable test of the worker accepts it`() {
        fun decision(failure: Exception) = PhotoOrphanCleanupWorker.execute({ throw failure }, { fail("cleaned") }, { it is IOException }).decision
        assertEquals(PhotoOrphanCleanupDecision.RETRY, decision(IOException()))
        assertEquals(PhotoOrphanCleanupDecision.FAILURE, decision(IllegalStateException()))
    }
}
