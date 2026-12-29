package nz.myinspection.core.application

import java.io.*
import java.nio.file.Files
import java.util.concurrent.FutureTask
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.archive.ArchiveIdentity

/** A backup file that the app wrote, checked beside the live data. The staging folder is in the folder of the live data. */
class RestoreFilesTest {
    private lateinit var live: DataFixture; private lateinit var backup: DataFixture; private lateinit var archive: ByteArray
    private lateinit var assembly: ApplicationAssembly; private lateinit var staging: StagingFolder
    private lateinit var phone: SwapFixture; private lateinit var files: RestoreFiles
    private var stuck = false; private var free = Long.MAX_VALUE; private var asks = 0; private var noSync = false; private var noMemory = false
    private val ready = CheckedBackup.Ready(DataFixture.NOW, backup = RestoreNumbers(2, 2, 2), live = RestoreNumbers(4, 4, 1))
    @BeforeTest fun setUp() {
        live = DataFixture(); backup = DataFixture(); stuck = false; phone = SwapFixture().also { it.prepare(it.staging) }; free = Long.MAX_VALUE; asks = 0; noSync = false; noMemory = false
        for (version in 1L..2) backup.photo(version, "new jpeg $version")
        val store = FullBackupTest.MemoryStore(); backup.assembly.fullBackup().run(backup.files, store, ArchiveIdentity("SAF", "provider", "a.mibk", null), TEST_PASSPHRASE, "1.0"); archive = store.bytes
        val (archived, shared, second, audio) = (1L..4).map { live.photo(it, "live jpeg $it") }
        live.execute("INSERT INTO local_asset_state VALUES ('$archived', 'hash', 1, 'ARCHIVED', 1, 'a test')")
        for ((from, to) in listOf(second to shared, audio to "audio/p/i/a.m4a")) live.execute("UPDATE photo SET rel_path = '$to' WHERE rel_path = '$from'")
        File(live.root, "settings").writeText("a setting")
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { live.db }, ClockMs { 9 }, Uuid7Generator())).assembly // Its time is not the one of the backup.
        staging = StagingFolder.claim(File(live.root, "restore")) { if (stuck && it.endsWith("myinspection.db")) throw IOException() else Files.delete(it) }!!; files = files()
    }
    @AfterTest fun tearDown() { staging.close(); live.close(); backup.close(); phone.close() }
    private fun files(limitMs: Long = 50, claim: () -> StagingFolder? = { staging }) = assembly.restoreFiles(swap(), claim, limitMs, { Long.MAX_VALUE }, {}) { memory(); openAsTheApp(it) }
    private fun memory() { if (noMemory) throw OutOfMemoryError() }
    /** A request reads the free space once, so [asks] counts the requests that got to the swap. */
    private fun swap() = RestoreSwap(phone.database, phone.media, phone.journal, listOf(staging.folder), { asks++; memory(); free }, { if (noSync) throw IOException() }, ::openAsTheApp)
    private fun nextStart() {
        staging.close(); val next = swap(); assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.RESTORED, next.run() to next.end)
        assertEquals(DatabaseCheck.Complete(2, 0, 2, 2), checkRestored(phone.database, phone.media, ::openAsTheApp)); assertEquals(listOf("new jpeg 1", "new jpeg 2"), phone.media.walk().filter { it.isFile }.map { it.readText() }.sorted().toList())
    }
    private fun writes() = assembly.gatedWrite {} is GatedWrite.Done
    private fun checked() = assertIs<CheckedBackup.Ready>(check()).also { assertEquals(ready, it) }
    /** After an end the archive is not read. */
    private fun noCheck() = assertFailsWith<IllegalStateException> { files.check(object : InputStream() { override fun read() = fail("the archive was read") }, TEST_PASSPHRASE) }
    /** Runs [task] on a thread of its own. Returns when that thread has the state [waits], or when the task is done. */
    private fun begin(task: FutureTask<*>, waits: Thread.State) { val runs = thread(isDaemon = true, block = task::run); while (runs.state != waits && !task.isDone) Thread.sleep(1) }
    /** The hash of each file beside the staging folder: the database, the photos and the setting. */
    private fun liveFiles() = live.root.walk().filter { it.isFile && !it.startsWith(staging.folder) }.associate { it.relativeTo(live.root).path to sha256Of(it.readBytes()) }
    private fun check(bytes: ByteArray = archive, passphrase: CharArray = TEST_PASSPHRASE): CheckedBackup {
        val before = liveFiles()
        return files.check(bytes.inputStream(), passphrase).also { assertEquals(before, liveFiles(), "the live files") }
    }

    @Test fun `the numbers of a backup stand beside the live ones, and the check changes no live file`() {
        assertEquals(6, liveFiles().size, "the database, four photos and the setting")
        assertEquals(ready, check()); assertIs<GatedWrite.Done<Unit>>(assembly.gatedWrite {}, "the app writes on")
    }

    @Test fun `a backup that the app cannot use gives its reason, and says if files of it stay`() {
        assertEquals(CheckedBackup.Refused(RestoreRefusal.PASSWORD_NOT_ACCEPTED, filesStay = false), check(passphrase = "wrong".toCharArray()))
        val newer = backup.files.database.readBytes().also { it[63] = 99 } // the version of the schema
        val bytes = ByteArrayOutputStream().also { BackupWriter.writeWith(it, TEST_PASSPHRASE, BackupScope.Full, 5L, "1.0", listOf(sourceFile("db.sqlite", newer)), TEST_ITERATIONS) }.toByteArray()
        for (stays in listOf(false, true)) { stuck = stays; assertEquals(CheckedBackup.Unusable(DatabaseCheck.NewerApp, filesStay = stays) to stays, check(bytes) to staging.folder.exists()) }
        assertEquals(CheckedBackup.Refused(RestoreRefusal.WRITE_FAILED, filesStay = true), check(), "the file still stays, so nothing is unpacked beside it")
        stuck = false; assertEquals(ready, check(), "the next check deletes what stayed"); assertEquals(setOf("myinspection.db", "media"), staging.folder.list()!!.toSet())
        assertFailsWith<IllegalStateException> { files { null }.check(archive.inputStream(), TEST_PASSPHRASE) }
    }

    @Test(timeOut = 120_000) fun `after a request that does not stand the same backup can be asked for again, and the next start has its data`() {
        val good = checked(); free = 0; assertEquals(RestoreRequest.LOW_STORAGE, files.request(good)); free = Long.MAX_VALUE
        noSync = true; assertEquals(RestoreRequest.NOT_ASKED, files.request(good)); noSync = false
        val from = System.nanoTime(); assembly.gatedWrite { assertNull(FutureTask { files.request(good) }.also { begin(it, Thread.State.TERMINATED) }.get(), "a write runs") }
        assertTrue(System.nanoTime() - from < 30_000_000_000, "the limit of the wait is 50 ms")
        assertTrue(writes()); assertEquals(Triple(RestoreRequest.STANDS, 3, false), Triple(files.request(good), asks, writes())); nextStart()
    }

    @Test fun `the swap gets no files but those of the present backup, also when a clear or a check leaves some`() {
        fun refused(old: CheckedBackup.Ready, case: String) { free = 0; assertEquals(RestoreRequest.NOT_ASKED to 0, files.request(old) to asks, case); free = Long.MAX_VALUE }
        phone.write(File(staging.folder, "myinspection.db"), "left"); refused(ready, "no check")
        val first = checked(); val second = checked(); refused(first, "an earlier check")
        stuck = true; assertFalse(files.clear()); refused(second, "a clear that failed")
        stuck = false; val third = checked(); assertEquals(CheckedBackup.Refused(RestoreRefusal.PASSWORD_NOT_ACCEPTED, false), check(passphrase = "wrong".toCharArray())); refused(third, "a refused check")
        val fourth = checked(); stuck = true; assertEquals(CheckedBackup.Refused(RestoreRefusal.WRITE_FAILED, true), check()); refused(fourth, "a check that left files"); stuck = false
        val fifth = checked(); noMemory = true; assertFailsWith<OutOfMemoryError> { check() }; noMemory = false; assertTrue(staging.folder.exists()); refused(fifth, "a check that threw")
        assertTrue(files.clear()); assertFalse(staging.folder.exists(), "a clear after an exception")
        val last = checked(); assertTrue(files.clear()); assertFalse(staging.folder.exists()); refused(last, "a clear")
    }

    @Test(timeOut = 120_000) fun `a clear or a check that begins while a request waits runs after its answer, and the next start has the whole backup`() {
        for (later in listOf<() -> Any>({ files.clear() }, { noCheck() })) {
            tearDown(); setUp(); files = files(limitMs = 60_000); val good = checked(); val request = FutureTask { files.request(good) }; val other = FutureTask(later)
            assembly.gatedWrite { begin(request, Thread.State.TIMED_WAITING); begin(other, Thread.State.BLOCKED); assertFalse(request.isDone || other.isDone, "the write still runs") }
            assertEquals(RestoreRequest.STANDS, request.get()); other.get(); nextStart()
        }
    }

    @Test(timeOut = 120_000) fun `after a request that can stand each later one has the same end at once, for each backup`() {
        val good = checked(); assertEquals(List(3) { RestoreRequest.STANDS } to 1, listOf(good, good, ready).map(files::request) to asks); noCheck()
        tearDown(); setUp(); phone.write(File(phone.journal, "ready/myinspection.db"), "earlier")
        checked().let { assertEquals(List(2) { RestoreRequest.EARLIER_RESTORE }, listOf(it, ready).map(files::request)) }; noCheck()
        tearDown(); setUp(); val third = checked(); noMemory = true; val first = assertFailsWith<OutOfMemoryError> { files.request(third) }; noMemory = false
        for (backup in listOf(third, ready)) assertSame(first, assertFails { files.request(backup) }); assertEquals(1, asks); noCheck()
    }
}
