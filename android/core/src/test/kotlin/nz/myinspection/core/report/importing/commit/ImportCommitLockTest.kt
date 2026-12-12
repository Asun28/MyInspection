package nz.myinspection.core.report.importing.commit

import app.cash.sqldelight.db.QueryResult
import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.core.db.DbTestFixtures.NOW

/** ImportCommitter's lock on real SQLite and real temporary directories: one committer at a time for one marker directory. */
class ImportCommitLockTest {
    private lateinit var f: ImportCommitFixture
    private lateinit var root: File
    private val lockFile get() = File(root, "state/report-import.lock")
    @BeforeTest fun setUp() { f = ImportCommitFixture(); root = createTempDirectory("import-commit-lock").toFile() }
    @AfterTest fun tearDown() { f.close(); root.deleteRecursively() }

    // The marker directory is root/state/report-import; its parent, state, does not exist until a committer creates it.
    private fun committer(afterStage: () -> Unit = {}, beforeReceipt: () -> Unit = {}, beforeLockOpen: () -> Unit = {}) = ImportCommitter(
        f.db, f.uuid, { NOW }, File(root, "media"), File(root, "state/report-import"), root, { source, out -> out.write(source.readBytes()) },
        { staged, media, relPath -> File(media, relPath).toPath().let { Files.move(staged.toPath(), Files.createDirectories(it.parent).resolve(it.fileName)) } },
        afterStage, beforeReceipt, beforeLockOpen)
    private fun files() = root.walk().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath }.sorted().toList()

    @Test fun `a second committer gets ImportCommitBusy and changes no file while the first is paused after staging and before its receipt`() {
        assertFalse(File(root, "state").exists())
        val snapshots = mutableListOf<List<String>>()
        val race: () -> Unit = {
            val b = committer(beforeLockOpen = { fail("a refused committer of this process opened the lock file") })
            snapshots.add(files())
            assertFailsWith<ImportCommitBusy> { b.recover() }
            assertFailsWith<ImportCommitBusy> { b.commit(f.plan(), f.imageBytes) }
            snapshots.add(files())
        }
        val id = assertIs<ImportCommitOutcome.Committed>(committer(afterStage = race, beforeReceipt = race).commit(f.plan(), f.imageBytes)).inspectionId
        val photo = "media/" + f.driver.executeQuery(null, "SELECT rel_path FROM photo", { c -> c.next(); QueryResult.Value(c.getString(0)!!) }, 0).value
        assertEquals(4, snapshots.size)
        snapshots.forEach { assertTrue(it.containsAll(listOf(photo, "state/report-import/$id.import", "state/report-import.lock")), "$it") }
        assertEquals(listOf(snapshots[0], snapshots[2]), listOf(snapshots[1], snapshots[3]))
        assertEquals(ImportRecoveryResult(), committer().recover())
        assertEquals(listOf(photo, "state/report-import.lock"), files())
    }

    @Test fun `the lock is free again after commit or recover throws`() {
        val thrown = assertFailsWith<IOException> { committer(afterStage = { throw IOException("after stage") }).commit(f.plan(), f.imageBytes) }
        assertEquals("after stage", thrown.message)
        assertEquals(ImportRecoveryResult(), committer().recover())
        f.db.transaction { assertFailsWith<IllegalStateException> { committer().recover() } }
        assertIs<ImportCommitOutcome.Committed>(committer().commit(f.plan(), f.imageBytes))
    }

    /** Starts ImportCommitLockHolder on the lock file and gives [block] its first line, or null after [seconds]. Every later wait is
     *  bounded as well: the holder's input closes, the holder gets [seconds] to exit, then it is killed and gets [seconds] again. */
    private fun withHolder(mode: String, seconds: Long, block: (String?) -> Unit): Process {
        lockFile.parentFile.mkdirs()
        val holder = ProcessBuilder(File(System.getProperty("java.home"), "bin/java").path, "-cp", System.getProperty("java.class.path"),
            ImportCommitLockHolder::class.java.name, lockFile.path, mode).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        try {
            block(CompletableFuture.supplyAsync { holder.inputReader().readLine() }.completeOnTimeout(null, seconds, SECONDS).join())
        } finally {
            try { holder.outputStream.close() } finally { if (!holder.waitFor(seconds, SECONDS)) holder.destroyForcibly().waitFor(seconds, SECONDS) }
        }
        return holder
    }

    @Test fun `a lock held by another process refuses recover and commit until that process exits`() {
        val holder = withHolder("hold", 30) { line ->
            assertEquals("locked", line)
            assertFailsWith<ImportCommitBusy> { committer().recover() }
            assertFailsWith<ImportCommitBusy> { committer().commit(f.plan(), f.imageBytes) }
            assertEquals(listOf("state/report-import.lock"), files())
        }
        assertEquals(0, holder.exitValue())
        assertIs<ImportCommitOutcome.Committed>(committer().commit(f.plan(), f.imageBytes))
    }

    @Test fun `a silent holder process is given up on after 2 seconds and killed`() {
        val started = System.nanoTime()
        val holder = withHolder("silent", 2) { line -> assertNull(line) }
        assertFalse(holder.isAlive)
        assertTrue(System.nanoTime() - started < SECONDS.toNanos(20))
    }
}

/** The second process of the cross-process tests. In hold mode it try-locks args[0], prints locked or busy, and holds the lock until
 *  its input closes. In silent mode it prints nothing and ignores its input for 60 seconds, so only a bounded wait and a kill end it. */
object ImportCommitLockHolder {
    @JvmStatic fun main(args: Array<String>) {
        if (args[1] == "silent") return Thread.sleep(60_000)
        FileChannel.open(Path.of(args[0]), CREATE, WRITE).use { println(if (it.tryLock() != null) "locked" else "busy"); System.`in`.read() }
    }
}
