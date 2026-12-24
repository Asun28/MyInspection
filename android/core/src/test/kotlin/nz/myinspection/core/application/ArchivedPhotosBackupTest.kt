package nz.myinspection.core.application

import java.io.*
import kotlin.test.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.archive.*

class ArchivedPhotosBackupTest {
    private lateinit var data: DataFixture; private lateinit var store: FullBackupTest.MemoryStore
    private lateinit var archived: String; private lateinit var kept: String; private lateinit var older: String

    /** Both photos are in the backup with the receipt [older]. Then one is archived and its file is gone. */
    @BeforeTest fun setUp() {
        data = DataFixture(); store = FullBackupTest.MemoryStore()
        archived = data.photo(1, "archived jpeg"); kept = data.photo(2, "kept jpeg"); older = verified()
        val entry = data.db.mediaArchiveQueries.selectVerifiedBackupReceiptEntries(older).executeAsList().single { it.rel_path == archived }
        data.execute("UPDATE photo SET content_hash = '${entry.content_hash}' WHERE rel_path = '$archived'") // as for a camera photo
        MediaArchiveLedger(data.db, { DataFixture.NOW }, Uuid7Generator())
            .recordAssetState(ArchiveAssetIdentity(archived, entry.content_hash, entry.byte_size), MediaArchiveState.ARCHIVED, "a test")
        assertTrue(File(data.files.mediaRoot, archived).delete())
    }
    @AfterTest fun tearDown() = data.close()
    private fun backUp() = data.assembly.fullBackup().run(data.files, store, ArchiveIdentity("SAF", "provider", "a.mibk", null), TEST_PASSPHRASE, "1.0").result
    private fun verified() = assertIs<FullBackupResult.Verified>(backUp()).receiptId
    private fun written() = RecordingSink().also { BackupReader.read(ByteArrayInputStream(store.bytes), TEST_PASSPHRASE, it) }.files.keys

    @Test fun `a backup leaves out an archived photo that an older backup holds, unless its file is there`() {
        verified(); assertEquals(setOf("db.sqlite", kept), written())
        File(data.files.mediaRoot, archived).writeText("archived jpeg")
        verified(); assertEquals(setOf("db.sqlite", kept, archived), written())
    }

    @Test fun `a photo without its file is missing if it is not archived or no valid backup holds it`() {
        val receipt = "verified_backup_receipt SET %s WHERE id = '$older'"; val entry = "verified_backup_receipt_entry SET %s WHERE receipt_id = '$older'"
        val state = "local_asset_state SET %s"; val hash = Pair("content_hash = 'x' || content_hash", "content_hash = substr(content_hash, 2)")
        for ((rows, change) in listOf(receipt to Pair("revoked_at = 1", "revoked_at = NULL"), receipt to Pair("verified_at = verified_at + 9", "verified_at = verified_at - 9"),
            receipt to Pair("scope_kind = 'property', scope_property_id = 'another'", "scope_kind = 'full', scope_property_id = NULL"),
            entry to Pair("byte_size = byte_size + 1", "byte_size = byte_size - 1"), entry to hash, "photo SET %s" to hash,
            state to Pair("state = 'PRESENT'", "state = 'ARCHIVED'"), state to Pair("state = 'RESTORING'", "state = 'ARCHIVED'"),
            "room_instance SET %s" to Pair("deleted_at = 1", "deleted_at = NULL"))) {
            data.execute("UPDATE ${rows.format(change.first)}")
            assertEquals(FullBackupResult.NoSnapshot(DataSnapshot.MissingFiles(listOf(archived))), backUp(), "$rows $change")
            data.execute("UPDATE ${rows.format(change.second)}")
        }
        assertEquals(1, store.writes, "the first backup only"); verified()
    }

    @Test fun `a copy that lost the row or the state of an archived photo is refused`() {
        for (loss in listOf("DELETE FROM photo WHERE rel_path = '$archived'", "DELETE FROM local_asset_state")) {
            val files = data.files.run { AppDataFiles(database, mediaRoot, staging) { copy -> open(copy).also { it.execute(null, loss, 0) } } }
            assertEquals<DataSnapshot>(DataSnapshot.DamagedDatabase, data.assembly.takeSnapshot(files), loss)
        }
    }
}
