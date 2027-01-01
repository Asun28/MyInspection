package nz.myinspection.core.application

import java.io.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.backup.format.TEST_PASSPHRASE
import nz.myinspection.core.media.PhotoOrphanCleanupDecision.*
import nz.myinspection.core.media.archive.*

/** Each wait ends the test with an error after 20 seconds. No order between the two threads depends on that time. */
class PhotoCleanupDuringBackupTest {
    private lateinit var data: DataFixture
    @BeforeTest fun setUp() { data = DataFixture() }
    @AfterTest fun tearDown() = data.close()

    private fun cleanup(beforeDelete: () -> Unit = {}) =
        data.assembly.photoCleanup().run(data.files.mediaRoot, { beforeDelete(); File(data.files.mediaRoot, it).delete() }, {}, {}).decision
    private fun backup(store: Store) = data.assembly.fullBackup().run(data.files, store, ArchiveIdentity("SAF", "provider", "a.mibk", null), TEST_PASSPHRASE, "1.0").result
    private fun <T> onAnotherThread(work: () -> T) = FutureTask(work).also { thread(isDaemon = true, block = it::run) }
    private fun <T> FutureTask<T>.end(): T = get(20, TimeUnit.SECONDS)

    /** A document whose provider calls [opened], [written] before each write, [ended] after the last byte or a failure, and [reopened]. */
    private class Store(val opened: () -> Unit = {}, val written: () -> Unit = {}, val ended: () -> Unit = {}, val reopened: () -> Unit = {}) : ArchiveStore {
        private val out = object : ByteArrayOutputStream() {
            override fun write(bytes: ByteArray, from: Int, count: Int) { written(); super.write(bytes, from, count) }
        }
        override fun <T> write(target: ArchiveIdentity, producer: (OutputStream) -> T): WrittenArchive<T> {
            opened()
            return WrittenArchive(target, try { producer(out) } finally { ended() })
        }
        override fun reopen(written: ArchiveIdentity): ArchiveReadback { reopened(); return ArchiveReadback(written, null, out.toByteArray().inputStream()) }
    }

    @Test(timeOut = 60_000) fun `until the archive is written a cleanup changes nothing and asks for another run, and the read-back does not hold it`() {
        val photo = File(data.files.mediaRoot, data.photo(1, "stored jpeg"))
        data.execute("UPDATE inspection SET deleted_at = 1") // a discarded draft, whose photos the next cleanup removes
        val reading = mutableSetOf<List<Any>>(); val after = mutableListOf<List<Any>>()
        fun now() = listOf<Any>(onAnotherThread { cleanup() }.end(), photo.exists(), data.db.photoQueries.selectActiveAssetPaths().executeAsList().size)
        val result = backup(Store(opened = { reading.add(now()) }, written = { reading.add(now()) }, reopened = { after.add(now()) }))
        assertEquals(setOf(listOf<Any>(RETRY, true, 1)) to listOf(listOf<Any>(SUCCESS, false, 0)), reading to after)
        assertIs<FullBackupResult.Verified>(result)
    }

    @Test(timeOut = 60_000) fun `a backup waits for the cleanup that runs before it reads the database`() {
        data.execute("UPDATE photo SET deleted_at = 1 WHERE rel_path = '${data.photo(1, "removed jpeg")}'")
        val order = mutableListOf<String>(); var snapshots = -1
        lateinit var backup: FutureTask<FullBackupResult>
        val decision = cleanup(beforeDelete = {
            backup = onAnotherThread { backup(Store(opened = { order += "backup" })) }
            val limit = System.nanoTime() + 20_000_000_000
            while (!data.assembly.photoFiles.hasQueuedThreads() && !backup.isDone) check(System.nanoTime() < limit && !Thread.interrupted()) { "the backup neither waits nor ends" }
            order += "cleanup"; snapshots = data.writes.size // a snapshot looks for the database file, and that adds one
        })
        assertIs<FullBackupResult.Verified>(backup.end())
        assertEquals(listOf(SUCCESS, 0, listOf("cleanup", "backup")), listOf(decision, snapshots, order))
    }

    @Test(timeOut = 60_000) fun `a cleanup runs again after each way a backup ends, and before a failed document is closed`() {
        val photo = data.photo(1, "stored jpeg"); val atClose = mutableListOf<Any>()
        fun fail(): Nothing = throw IOException("the provider")
        fun way(result: String, store: Store) {
            assertEquals(result, runCatching { backup(store).toString() }.getOrElse { it.toString() }.substringBefore("(receiptId"))
            assertEquals(SUCCESS to 1, cleanup() to data.assembly.photoFiles.availablePermits(), result)
        }
        way("Failed(failure=VERIFY_UNAVAILABLE)", Store(opened = ::fail))
        way("Failed(failure=VERIFY_UNAVAILABLE)", Store(written = ::fail, ended = { atClose += cleanup() }))
        way("Failed(failure=VERIFY_UNAVAILABLE)", Store(reopened = ::fail))
        way("java.lang.IllegalStateException: the provider", Store(opened = { error("the provider") }))
        way("Verified", Store())
        File(data.files.mediaRoot, photo).delete()
        way("NoSnapshot(problem=MissingFiles(relPaths=[$photo]))", Store())
        assertEquals(listOf<Any>(SUCCESS), atClose)
        data.execute("UPDATE photo SET deleted_at = 1 WHERE rel_path = '${data.photo(2, "removed jpeg")}'")
        assertFailsWith<IllegalStateException> { cleanup(beforeDelete = { error("the cleanup") }) }
        assertEquals(1, data.assembly.photoFiles.availablePermits(), "after a cleanup that throws")
    }
}
