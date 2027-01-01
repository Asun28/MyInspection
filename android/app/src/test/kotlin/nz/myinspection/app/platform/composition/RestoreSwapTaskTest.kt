package nz.myinspection.app.platform.composition

import app.cash.sqldelight.db.SqlDriver
import java.io.*
import java.lang.reflect.Proxy
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.app.feature.restore.*
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest
import nz.myinspection.app.platform.AppStorageEnvironment
import nz.myinspection.core.application.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.ContentHash

class RestoreSwapTaskTest {
    private val root = createTempDirectory("restore-task-").toRealPath().toFile()
    private val data = File(root, "ce"); private val noBackup = File(data, "no_backup"); private val staging = File(noBackup, "staging")
    private val database = File(data, "databases/myinspection.db"); private val media = File(data, "files/media"); private val synced = mutableSetOf<File>()
    private val environment = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AppStorageEnvironment::class.java)) { _, method, args ->
        when (method.name) {
            "isDeviceProtectedStorage" -> false
            "getAppDataDir" -> data
            "getDeviceProtectedDataDir" -> File(root, "de")
            "getNoBackupFilesDir" -> noBackup
            "usableBytes" -> if ((args[0] as File).isDirectory) 1L shl 30 else 0L // as Android does
            else -> error(method.name)
        }
    } as AppStorageEnvironment
    private fun swap() = restoreSwap(environment, database, media, { synced += it }) { fail("no database opens") }
    private fun write(file: File, text: String) { file.parentFile.mkdirs(); file.writeText(text) }

    @BeforeTest fun setUp() { synced.clear(); for (file in listOf(noBackup, media, database.parentFile, File(root, "de"))) file.mkdirs() }
    @AfterTest fun tearDown() { root.deleteRecursively() }

    @Test fun `a start ends an unfinished restore in the folders of the app and keeps the markers of the report import`() {
        write(database, "new"); write(File(noBackup, "restore-journal/run/old/myinspection.db"), "old"); File(noBackup, "restore-journal/run/media").mkdirs()
        for (name in listOf("restore/x", "backup/x", "report-import/m.import")) write(File(staging, name), name)
        assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run())
        assertEquals(listOf("old", "NOT_RESTORED"), listOf(database.readText(), File(noBackup, "restore-journal").list()!!.single()))
        assertEquals(listOf("report-import/m.import"), staging.walk().filter { it.isFile }.map { it.readText() }.toList())
        assertTrue(synced.containsAll(listOf(noBackup, database.parentFile, media.parentFile)), "$synced")
    }

    @Test fun `a backup works on the database and the photos of the app, in a folder that the next start empties`() {
        val files = backupFiles(environment, database, media) { fail("no database opens") }
        assertEquals(listOf(database, media, File(staging, "backup")), listOf(files.database, files.mediaRoot, files.staging))
        write(File(files.staging, "snapshot.db"), "left by a backup"); assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run()); assertFalse(files.staging.exists())
    }

    @Test fun `a request reads the free space of a folder that exists`() {
        write(File(staging, "restore/myinspection.db"), "new"); media.delete() // Only a photo makes the media folder.
        assertEquals(RestoreRequest.STANDS, StagingFolder.claim(File(staging, "restore"))!!.use { swap().request(it) })
        assertTrue(File(noBackup, "restore-journal/ready/myinspection.db").isFile); assertContains(synced, staging)
    }

    /** The run holds its folder until the process ends, so this test has a root of its own. The next start gets a copy of the files as they are in the middle of the check. */
    @Test fun `a check unpacks a backup into the folder of a restore, which the next start empties`() = RestoreSwapTaskTest().run { val next = RestoreSwapTaskTest(); setUp(); try { checkABackup(next) } finally { tearDown(); next.tearDown() } }
    private fun checkABackup(next: RestoreSwapTaskTest) {
        val driver = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, _, _ -> fail("no SQL runs") } as SqlDriver; write(database, "live"); media.delete()
        val app = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, SystemClockMs, Uuid7Generator())).assembly
        val opened = mutableListOf<File>(); val files = app.restoreFiles(environment, database, media, { synced += it }) { opened += it; root.copyRecursively(next.root, overwrite = true); throw IOException("no driver") }
        val copy = ByteArray(64).also { it[63] = 1 }; val archive = ByteArrayOutputStream() // the version of the schema is at the end
        BackupWriter.write(archive, "pass".toCharArray(), BackupScope.Full, 5, "1.0", listOf(BackupSourceFile(BackupFileEntry("db.sqlite", 64, ContentHash.sha256Hex(copy)), null) { copy.inputStream() }))
        assertEquals<Any>(CheckedBackup.Unusable(DatabaseCheck.NotChecked, filesStay = false), files.check(archive.toByteArray().inputStream(), "pass".toCharArray()))
        assertEquals(File(staging, "restore"), opened.single().parentFile); assertContentEquals(copy, File(next.staging, "restore/myinspection.db").readBytes())
        assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(next::swap).run())
        for (after in listOf(this, next)) assertEquals(listOf(after.database to "live"), after.root.walk().filter { it.isFile }.map { it to it.readText() }.toList())
    }

    @Test(timeOut = 120_000) fun `the process ends after the app asked Android to open it again, also when Android refuses or does not answer`() {
        class End : Error()
        val calls = mutableListOf<String>(); val caller = Thread.currentThread()
        for ((limit, open) in listOf<Pair<Long, () -> Unit>>(60_000L to { Thread.sleep(200); calls += "open" }, 60_000L to { Thread.currentThread().setUncaughtExceptionHandler { _, _ -> calls += "crash" }; throw SecurityException() },
                200L to { Thread.sleep(600_000) }, 60_000L to { caller.interrupt(); Thread.sleep(600_000) }))
            assertFailsWith<End> { startAgain(open, limit) { calls += "end"; throw End() } }
        assertEquals(listOf("open", "end", "end", "end", "end"), calls)
    }

    @Test fun `the start that ended a restore says how, until the user has seen it, and a start without an end says so only after a request`() {
        val mark = RestoreMark(CaptureDefaultsStoreTest().preferences(mutableMapOf())); val end = File(noBackup, "restore-journal/RESTORED"); val later = mutableListOf<() -> Unit>()
        fun start() = restoreNotice(listOf(RestoreSwapTask(::swap).also { assertEquals(RecoveryStatus.COMPLETED, it.run()) }), mark) { later += it }
        assertNull(start(), "no restore"); mark.set(); assertEquals("Nothing was restored", start()?.title)
        end.mkdirs(); repeat(2) { assertEquals("Backup restored", start()!!.title) }
        val seen = start()!!; assertTrue(seen.isOpen); seen.close(); assertFalse(seen.isOpen); assertTrue(end.exists(), "the deletion runs on another thread")
        later.single()(); assertEquals(listOf(false, false), listOf(end.exists(), mark.isSet)); assertNull(start())
        end.mkdirs(); assertEquals(listOf(1, 2), listOf(start()!!.lines.size, StagingFolder.claim(File(staging, "restore"))!!.use { start()!!.lines.size }), "files stay")
        val kept = mutableMapOf<String, Any?>("asked" to ""); val deleted = mutableListOf<Boolean>()
        for (works in listOf(false, true)) RestoreMark(CaptureDefaultsStoreTest().preferences(kept, succeed = works)).let { m -> RestoreNotice.of(RestoreEnd.RESTORED, false, m, { it() }) { deleted += m.isSet }!!.close() }
        assertEquals(listOf(false), deleted, "the end goes only after the mark")
    }

    @Test fun `the first start after an update finds nothing and makes nothing`() {
        media.delete(); val before = root.walk().toList()
        assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run()); assertEquals(before, root.walk().toList())
    }

    @Test fun `a storage that the policy refuses keeps the database closed`() {
        noBackup.delete(); noBackup.writeText("no folder")
        assertEquals(RecoveryStatus.PENDING, RestoreSwapTask(::swap).run())
    }
}
