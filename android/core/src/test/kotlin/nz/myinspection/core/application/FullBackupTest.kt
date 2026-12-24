package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.*
import java.nio.file.Files
import kotlin.test.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.archive.*

class FullBackupTest {
    private lateinit var data: DataFixture
    private lateinit var store: MemoryStore
    @BeforeTest fun setUp() { data = DataFixture(); store = MemoryStore() }
    @AfterTest fun tearDown() = data.close()
    private fun run(backup: FullBackup = data.assembly.fullBackup()) = backup.run(data.files, store, ArchiveIdentity("SAF", "provider", "a.mibk", null), TEST_PASSPHRASE, "1.0")
    private fun ended(result: FullBackupResult) = FullBackupRun(result, filesStay = false)
    private fun receipts() = data.db.mediaArchiveQueries.selectAllVerifiedBackupReceipts().executeAsList().map { it.id }

    @Test fun `a verified backup opens with the password, holds every file, counts the inspections and has a receipt`() {
        val path = data.photo(1, "stored jpeg")
        repeat(3) { DbTestFixtures.insertDraftInspection(data.db, Uuid7Generator(), "property $it", "a template") }
        data.execute("UPDATE inspection SET deleted_at = 1 WHERE property_id = 'property 0'")
        val run = run()
        assertEquals(receipts().map { ended(FullBackupResult.Verified(it, inspections = 3)) }, listOf(run), "the draft of the photo and two of three others")
        assertFalse(data.files.staging.exists())
        val opened = RecordingSink()
        val manifest = BackupReader.read(ByteArrayInputStream(store.bytes), TEST_PASSPHRASE, opened)
        assertEquals(listOf(BackupScope.Full, DataFixture.NOW, "1.0"), manifest.run { listOf(scope, createdAtMs, appVersion) })
        assertEquals(setOf("db.sqlite", path) to "stored jpeg", opened.files.keys to opened.files.getValue(path).decodeToString())
        val copy = File(data.root, "opened.db").apply { writeBytes(opened.files.getValue("db.sqlite")) }
        JdbcSqliteDriver("jdbc:sqlite:${copy.path}").use { assertEquals(listOf(path), MyInspectionDatabase(it).photoQueries.selectActiveAssetPaths().executeAsList()) }
    }

    @Test fun `without a snapshot the destination is not touched`() {
        val gone = data.photo(1, null)
        assertEquals(ended(FullBackupResult.NoSnapshot(DataSnapshot.MissingFiles(listOf(gone)))), run())
        assertEquals(listOf(0, 0, false), listOf(store.writes, receipts().size, data.files.staging.exists()))
    }

    @Test fun `an archive that reads back changed, a second run and a retired assembly give no receipt`() {
        data.photo(1, "stored jpeg"); store.damage = true
        store.during = { assertEquals(ended(FullBackupResult.NotStarted), run()) }
        repeat(2) { assertEquals(ended(FullBackupResult.Failed(ArchiveReceiptFailure.VERIFY_READBACK_MISMATCH)), run()) }
        data.assembly.retire(); data.files.staging.mkdirs()
        assertEquals(ended(FullBackupResult.NotStarted) to true, run() to data.files.staging.exists())
        assertEquals(2 to emptyList(), store.writes to receipts())
    }

    @Test fun `a file that stays is reported beside the result, and it stops the next backup`() {
        data.photo(1, "stored jpeg")
        val stuck = data.assembly.fullBackup { folder -> StagingFolder.claim(File("$folder-2")) { if (it.endsWith("snapshot.db")) throw IOException() else Files.delete(it) } }
        val run = run(stuck)
        assertEquals(receipts().map { FullBackupRun(FullBackupResult.Verified(it, inspections = 1), filesStay = true) }, listOf(run))
        assertEquals(FullBackupRun(FullBackupResult.NoSnapshot(DataSnapshot.Failed), filesStay = true) to 1, run(stuck) to store.writes)
        store.during = { error("the provider") }
        assertFailsWith<IllegalStateException> { run() }; assertFalse(data.files.staging.exists())
    }

    internal class MemoryStore : ArchiveStore {
        var bytes = ByteArray(0); var writes = 0; var damage = false; var during = {}
        override fun <T> write(target: ArchiveIdentity, producer: (OutputStream) -> T): WrittenArchive<T> {
            writes++; during()
            val out = ByteArrayOutputStream()
            return WrittenArchive(target, producer(out)).also { bytes = out.toByteArray(); if (damage) bytes[bytes.size / 2]++ }
        }
        override fun reopen(written: ArchiveIdentity) = ArchiveReadback(written, null, ByteArrayInputStream(bytes))
    }
}
