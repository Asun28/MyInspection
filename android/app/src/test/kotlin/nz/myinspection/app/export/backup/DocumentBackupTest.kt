package nz.myinspection.app.export.backup

import java.io.*
import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.media.archive.*

class DocumentBackupTest {
    private val files = AppDataFiles(File("a"), File("b"), File("c")) { error("not opened") }
    private val verified = FullBackupRun(FullBackupResult.Verified("r", 1), filesStay = false)
    private fun failed(why: ArchiveReceiptFailure) = FullBackupRun(FullBackupResult.Failed(why), filesStay = true)
    private val full = { throw IOException("write failed: ENOSPC (No space left on device)") }

    /** Runs [backup] in place of the full backup, with a check of what reaches it. */
    private fun run(document: DocumentAccess, backup: (ArchiveStore, ArchiveIdentity) -> FullBackupRun) = DocumentBackup({ data, store, target, passphrase, version ->
        assertEquals(listOf(files, "pass", "1.0"), listOf(data, String(passphrase), version))
        backup(store, target)
    }, files, "1.0", document).run("content://x/1", "x", "pass".toCharArray())

    @Test fun `a verified backup is finished in the document of the user`() {
        val document = MemoryDocument()
        val result = run(document) { store, target ->
            assertEquals(ArchiveIdentity("SAF_DOCUMENT", "x", "content://x/1", null), target)
            store.write(target) { it.write(1) }
            verified
        }
        assertEquals(DocumentBackupResult(Result.success(verified), null, unfinished = false), result)
        assertEquals(1, document.bytes.size)
    }

    @Test fun `only a document that the run tried to write is called unfinished`() {
        val unavailable = failed(ArchiveReceiptFailure.VERIFY_UNAVAILABLE)
        for ((document, reason, unfinished) in listOf(
            Triple(MemoryDocument { if (it == "read 1") full() }, DocumentFailure.FULL, false),
            Triple(MemoryDocument(byteArrayOf(7)), DocumentFailure.NOT_EMPTY, false),
            Triple(MemoryDocument { if (it == "open 2") full() }, DocumentFailure.FULL, true),
            Triple(MemoryDocument { if (it == "write 2") full() }, DocumentFailure.FULL, true),
        )) {
            val result = run(document) { store, target -> assertFailsWith<IOException> { store.write(target) { it.write(1) } }; unavailable }
            assertEquals(DocumentBackupResult(Result.success(unavailable), reason, unfinished), result)
        }
        val noSnapshot = FullBackupRun(FullBackupResult.NoSnapshot(DataSnapshot.Failed), filesStay = false)
        assertEquals(DocumentBackupResult(Result.success(noSnapshot), null, unfinished = false), run(MemoryDocument()) { _, _ -> noSnapshot })
    }

    @Test fun `an exception that takes no suppressed exception comes back, and the document is unfinished only after a write`() {
        val thrown = object : RuntimeException("no receipt", null, false, false) {}
        for (writes in listOf(false, true)) {
            val result = run(MemoryDocument()) { store, target -> if (writes) store.write(target) { }; throw thrown }
            assertEquals(DocumentBackupResult(Result.failure(thrown), null, unfinished = writes), result)
        }
    }

    @Test fun `bytes that the reader refused are no failure of the provider, also if its close fails`() {
        val refused = failed(ArchiveReceiptFailure.VERIFY_READBACK_MISMATCH)
        val result = run(MemoryDocument { if (it == "close 3") full() }) { store, target ->
            store.write(target) { it.write(1) }
            assertFailsWith<IOException> { store.reopen(target).input.close() }
            refused
        }
        assertEquals(DocumentBackupResult(Result.success(refused), null, unfinished = true), result)
    }
}
