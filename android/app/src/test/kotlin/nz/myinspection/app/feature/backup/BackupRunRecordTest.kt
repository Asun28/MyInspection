package nz.myinspection.app.feature.backup

import java.io.*
import kotlin.test.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest
import nz.myinspection.core.application.*

class BackupRunRecordTest {
    private var attemptFile = mutableMapOf<String, Any?>(); private var detailsFile = mutableMapOf<String, Any?>()
    private var now = 0L
    @BeforeTest fun setUp() { attemptFile = mutableMapOf(); detailsFile = mutableMapOf(); now = 1000 }

    /** A new run on the two files, as a new process makes it. The clock goes on by one with each look. */
    private fun run(result: FullBackupResult? = FullBackupResult.Verified("r", 7), succeed: Boolean = true, content: String = "", on: (String) -> Unit = {}) =
        BackupRun({ DocumentBackup({ _, store, target, _, _ -> on("start"); store.write(target) { it.write(1) }; FullBackupRun(result ?: throw OutOfMemoryError(), filesStay = false) },
            AppDataFiles(File("a"), File("b"), File("c")) { error("not opened") }, "1.0", it) }, MemoryDocument(content.toByteArray(), on = on), attempts(attemptFile, succeed), details(detailsFile, succeed), { now++ }, OneRun({ it() }, { it() }))
    private fun BackupRun.start(name: String?, own: RunPassword = RunPassword("pass".toCharArray())) = start(BackupDocument("content://x/1", "x", name), own)
    private fun broken(thrown: Throwable) = object : HashMap<String, Any?>() { override fun putAll(from: Map<out String, Any?>) = throw thrown }

    @Test fun `a verified backup stores its details, and a failed one after it keeps them`() {
        attemptFile = broken(IllegalStateException("no space")) // One file that fails stops no write to the other.
        run().start("a.mibk")
        val details = BackupDetails("r", 1000, 7, "a.mibk")
        assertEquals(details, details(detailsFile).read("r"), "the time of the data is the start of the run")
        for (result in listOf(null, FullBackupResult.NotStarted)) { run(result).start("b.mibk"); assertEquals(details, details(detailsFile).read("r")) }
        run(FullBackupResult.Verified("r2", 8)).start(null)
        assertEquals(BackupDetails("r2", 1003, 8, null), details(detailsFile).read("r2"))
    }

    @Test fun `a new process reads how the latest attempt ended, or what a killed run left`() {
        assertNull(run().state.attempt)
        val left = mutableListOf<BackupAttempt?>(); val shown = mutableListOf<BackupPhase?>(); lateinit var run: BackupRun
        attemptFile = object : HashMap<String, Any?>() { override fun putAll(from: Map<out String, Any?>) { shown += run.state.phase; super.putAll(from) } }
        detailsFile = broken(IllegalStateException("no space"))
        run = run { if (it in listOf("start", "open 1", "open 2")) left += attempts(attemptFile).read() }; run.start("a.mibk")
        val looked = BackupAttempt(1000, "a.mibk", unfinished = false)
        assertEquals(listOf<BackupAttempt?>(looked, looked, BackupAttempt(1000, "a.mibk")), left, "unfinished only from the open for writing on")
        assertEquals(listOf<BackupPhase?>(BackupPhase.PREPARING, BackupPhase.PREPARING, BackupPhase.WRITING), shown, "the end is stored before the state shows it")
        assertEquals(BackupAttempt(1000, "a.mibk", BackupOutcome.VERIFIED, unfinished = false, filesStay = false), run().state.attempt)
        run(null).start("b.mibk")
        assertEquals(BackupAttempt(1001, "b.mibk", BackupOutcome.UNEXPECTED), run().state.attempt)
    }

    @Test fun `an older backup that the user picked is never named as unfinished`() {
        val left = mutableListOf<List<Boolean?>>(); lateinit var run: BackupRun
        run = run(content = "older") { left += listOf(attempts(attemptFile).read()?.unfinished, run.state.attempt?.unfinished) }; run.start("older.mibk")
        assertEquals(List(4) { listOf<Boolean?>(false, false) }, left, "the file and the state at start, open, read and close")
        assertEquals(false, run.state.attempt?.unfinished)
        assertEquals("older.mibk" to false, run().state.attempt?.run { documentName to unfinished })
    }

    @Test fun `files that cannot be written stop no backup and hide no result`() {
        for (file in listOf<MutableMap<String, Any?>>(mutableMapOf(), broken(IllegalStateException("no space")), broken(OutOfMemoryError()))) {
            attemptFile = file; detailsFile = file; val own = RunPassword("pass".toCharArray()); val run = run(succeed = file !is LinkedHashMap); run.start("a.mibk", own)
            assertEquals(null to BackupOutcome.VERIFIED, run.state.phase to run.state.attempt?.outcome)
            assertFails("the password is closed") { own.characters }
        }
    }

    companion object {
        /** The run of a composition that makes no backup. */
        fun unused() = BackupRun({ error("a backup was made") }, MemoryDocument(), attempts(), details(), { 0 }, OneRun({ it() }, { it() }))
        fun attempts(file: MutableMap<String, Any?> = mutableMapOf(), succeed: Boolean = true) = BackupAttemptStore(CaptureDefaultsStoreTest().preferences(file, succeed = succeed))
        fun details(file: MutableMap<String, Any?> = mutableMapOf(), succeed: Boolean = true) = BackupDetailsStore(CaptureDefaultsStoreTest().preferences(file, succeed = succeed))
    }
}
