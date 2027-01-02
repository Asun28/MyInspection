package nz.myinspection.app.platform.composition

import android.content.Context
import android.content.res.AssetManager
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Path
import kotlin.test.*
import nz.myinspection.app.feature.backup.*
import nz.myinspection.app.feature.restore.*
import nz.myinspection.core.application.*
import nz.myinspection.core.db.MyInspectionDatabase

class AppCompositionTest {
    @Test
    fun `a pending recovery task yields Maintenance without opening the database`() {
        val pending = object : StartupRecoveryTask {
            override val name = "restore-journal"
            override fun run() = RecoveryStatus.PENDING
        }
        val result = AppComposition.compose(listOf(pending), { fail("the database opened during maintenance") },
            TemplateAssetSource { fail("an asset opened during maintenance") },
            readable = { fail("a photo read during maintenance") }, exports = { fail("exports built during maintenance") }, backup = { fail("a backup run built during maintenance") }, restore = { fail("a restore run built during maintenance") })
        assertEquals(CompositionResult.Maintenance("restore-journal"), result)
    }

    @Test
    fun `AppServices and the composition result expose no database, driver, context, asset manager, file or path`() {
        val banned = listOf(MyInspectionDatabase::class.java, SqlDriver::class.java, Context::class.java,
            AssetManager::class.java, File::class.java, Path::class.java)
        val seen = mutableSetOf<Class<*>>()
        for (cls in listOf(AppServices::class.java, CompositionResult::class.java,
            CompositionResult.Ready::class.java, CompositionResult.Maintenance::class.java)) {
            cls.methods.forEach { seen += it.returnType; seen += it.parameterTypes }
            cls.constructors.forEach { seen += it.parameterTypes }
            cls.fields.forEach { seen += it.type }
        }
        val services = listOf(RoomSaver::class.java, InspectionFinalizer::class.java, TemplateCatalog::class.java,
            Drafts::class.java, History::class.java,
            PhotoRun::class.java,
            Properties::class.java,
            CaptureReads::class.java,
            ReportExports::class.java,
            BackupRun::class.java, BackupStatus::class.java, RestoreRun::class.java,
        )
        assertTrue(seen.containsAll(services + AppServices::class.java), "the walk missed the services: $seen")
        assertEquals(emptyList(), seen.filter { type -> banned.any { it.isAssignableFrom(type) } })
    }

    private class DatabaseCalled(call: String) : AssertionError("the database was called: $call")

    private val exports = ReportExports { _, _, _ -> fail("a report was exported") }

    private val backup = BackupRunRecordTest.unused(); private val restore = RestoreRunTest.unused()

    /** Composes on a database whose driver throws [DatabaseCalled] on any call, with no template asset and a photo port that fails on any call. */
    private fun composeReady() = assertIs<CompositionResult.Ready>(AppComposition.compose(emptyList(), {
        MyInspectionDatabase(Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, m, _ ->
            throw DatabaseCalled(m.name) } as SqlDriver)
    }, TemplateAssetSource { null }, readable = { fail("compose read a photo") }, exports = { exports }, backup = { backup }, restore = { restore }))

    @Test
    fun `compose builds Drafts, History, PhotoRun, Properties and CaptureReads without SQL, and the process keeps one Ready composition`() {
        val ready = composeReady()
        assertIs<Drafts>(ready.services.drafts)
        assertIs<History>(ready.services.history)
        assertIs<PhotoRun>(ready.services.photoRun)
        assertIs<Properties>(ready.services.properties)
        assertIs<CaptureReads>(ready.services.captureReads)
        assertSame(exports, ready.services.reportExports)
        assertSame(backup, ready.services.backupRun); assertSame(restore, ready.services.restoreRun)
        assertFailsWith<DatabaseCalled> { ready.services.backupStatus.lastVerified() }
        var composed = 0; val cleared = mutableListOf<Int>(); val clear: () -> Unit = { cleared += composed }
        assertIs<CompositionResult.Maintenance>(AppComposition.forProcess(clear) { composed++; CompositionResult.Maintenance("journal") })
        assertFailsWith<DatabaseCalled> { AppComposition.forProcess({ clear(); throw DatabaseCalled("none") }) { composed++; ready } }
        assertSame(ready, AppComposition.forProcess(clear) { composed++; ready })
        assertSame(ready, AppComposition.forProcess(clear) { composed++; composeReady() })
        assertEquals(3 to listOf(2, 3), composed to cleared, "the copies go after each Ready that is not kept yet, and only then")
    }

    @Test
    fun `compose calls no database for the photo cleanup, and a run of it reaches the database of the composition`() {
        val cleanup = composeReady().photoCleanup
        assertFailsWith<DatabaseCalled> { cleanup.run(File("no-such-media-root"), { fail("a file was deleted") }, {}) {} }
    }

    @Test
    fun `no method of AppServices returns a PhotoCleanup`() = assertEquals(emptyList(),
        AppServices::class.java.methods.filter { PhotoCleanup::class.java.isAssignableFrom(it.returnType) })
}
