package nz.myinspection.app.feature.backup

import java.io.*
import kotlin.test.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.core.application.*
import nz.myinspection.core.media.archive.*

class BackupRunTest {
    private val files = AppDataFiles(File("a"), File("b"), File("c")) { error("not opened") }
    private val chosen = BackupDocument("content://x/1", "x", "a.mibk")
    private fun password() = RunPassword("pass".toCharArray())
    private var stays = false

    /** Writes and reads back 4 bytes, as the full backup does with the archive. */
    private val whole = FullBackup { _, store, target, _, _ ->
        val written = runCatching { store.write(target) { it.write("data".toByteArray()) }; store.reopen(target).input.close() }.isSuccess
        FullBackupRun(if (written) FullBackupResult.Verified("r", 7) else FullBackupResult.Failed(ArchiveReceiptFailure.VERIFY_UNAVAILABLE), stays)
    }
    private fun run(document: MemoryDocument = MemoryDocument(), work: (() -> Unit) -> Unit = { it() }, backup: () -> FullBackup = { whole }) =
        BackupRun({ DocumentBackup(backup(), files, "1.0", it) }, document, BackupRunRecordTest.attempts(), BackupRunRecordTest.details(), { 1000 }, OneRun(work) { it() })
    private fun ended(outcome: BackupOutcome, unfinished: Boolean = false, filesStay: Boolean = false) =
        listOf(null, BackupAttempt(1000, "a.mibk", outcome, unfinished, filesStay))
    private fun BackupRun.seen() = listOf(state.phase, state.attempt)

    @Test fun `a backup shows its phases and its bytes, and gets the chosen document and the array of the password`() {
        val seen = mutableListOf<String>(); val password = password(); val held = password.characters; stays = false
        lateinit var run: BackupRun
        fun look(call: String) { seen += "$call ${run.state.phase} ${run.state.bytes}"; assertEquals(BackupAttempt(1000, "a.mibk", unfinished = call !in listOf("start", "open 1")), run.state.attempt) }
        run = run(MemoryDocument { if (it in listOf("open 1", "open 2", "close 2", "open 3")) look(it) }) { FullBackup { data, store, target, passphrase, version ->
            assertSame(held, passphrase); assertEquals("content://x/1" to "x", target.objectRef to target.destinationRef); look("start"); whole.run(data, store, target, passphrase, version) } }
        assertNull(run.state.attempt)
        assertTrue(run.start(chosen, password))
        assertEquals(listOf("start PREPARING 0", "open 1 PREPARING 0", "open 2 ENCRYPTING 0", "close 2 WRITING 4", "open 3 VERIFYING 4"), seen)
        assertEquals(ended(BackupOutcome.VERIFIED), run.seen())
    }

    @Test fun `a second start changes no state`() {
        lateinit var held: () -> Unit
        val run = run(work = { held = it })
        assertTrue(run.start(chosen, password())); val state = run.state
        assertFalse(run.start(BackupDocument("content://x/2", "x", "b.mibk"), password()))
        assertSame(state, run.state); assertEquals(BackupPhase.PREPARING, state.phase)
    }

    @Test fun `each end says why, and what stays of this backup or of the one before it`() {
        val full = MemoryDocument { if (it == "close 2") throw IOException("write failed: ENOSPC (No space left on device)") }
        var work: (() -> Unit) -> Unit = { it() }; var backup: () -> FullBackup = { whole }; stays = true
        val run = run(full, { work(it) }) { backup() }
        fun next(): List<Any?> { assertTrue(run.start(chosen, password())); return run.seen() }
        assertEquals(ended(BackupOutcome.DESTINATION_FULL, unfinished = true, filesStay = true), next())
        backup = { FullBackup { _, _, _, _, _ -> FullBackupRun(FullBackupResult.NotStarted, filesStay = false) } }
        assertEquals(ended(BackupOutcome.NOT_STARTED, filesStay = true), next(), "nobody deleted the files of the first")
        backup = { error("no backup") }; assertEquals(ended(BackupOutcome.UNEXPECTED, filesStay = true), next())
        backup = { whole }; work = { throw OutOfMemoryError("no thread") }; assertEquals(ended(BackupOutcome.UNEXPECTED, filesStay = true), next())
        work = { it() }; stays = false; assertEquals(ended(BackupOutcome.VERIFIED), next())
        backup = { error("no backup") }; assertEquals(ended(BackupOutcome.UNEXPECTED), next())
        backup = { FullBackup { _, _, _, _, _ -> throw OutOfMemoryError() } }; assertEquals(ended(BackupOutcome.UNEXPECTED, filesStay = true), next())
        val first = run(backup = { error("no backup") }); assertTrue(first.start(chosen, password()))
        assertEquals(ended(BackupOutcome.UNEXPECTED), first.seen(), "no attempt before it left files")
    }
}
