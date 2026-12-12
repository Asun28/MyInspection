package nz.myinspection.core.report.importing.commit

import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.util.concurrent.ConcurrentHashMap
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.media.NoFollowLeafDeletion

/** The result of one commit: the new draft, or the live code that refused the plan. */
sealed interface ImportCommitOutcome {
    data class Committed(val inspectionId: String) : ImportCommitOutcome
    data class Rejected(val reason: ImportLiveRejection) : ImportCommitOutcome
}

/** Another committer, in this process or another, holds the lock beside the marker directory. The caller may retry later. */
class ImportCommitBusy(lockFile: Path) : IOException("another import commit or recovery holds $lockFile")

/** Commits a reviewed plan: recovery, a live recheck, every photo staged, then one draft transaction. */
class ImportCommitter internal constructor(
    private val db: MyInspectionDatabase, private val uuid: Uuid7Generator, clock: ClockMs, mediaRoot: File, private val markerDir: File, durableRoot: File,
    encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher, private val afterStage: () -> Unit, beforeReceipt: () -> Unit,
    private val beforeLockOpen: () -> Unit = {},
) {
    constructor(db: MyInspectionDatabase, mediaRoot: File, markerDir: File, durableRoot: File, encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher) :
        this(db, Uuid7Generator(), SystemClockMs, mediaRoot, markerDir, durableRoot, encoder, publisher, {}, {})

    private val recovery = ImportCommitRecovery(db, mediaRoot, markerDir)
    private val staging = ImportMediaStaging(markerDir, durableRoot, mediaRoot, encoder, publisher)
    private val writer = ImportDraftWriter(db, uuid, clock, beforeReceipt)
    private val lockFile: Path = markerDir.toPath().toAbsolutePath().normalize().let { it.resolveSibling("${it.fileName}.lock") }

    /** Resolves every attempt the marker directory records. Refuses an enclosing transaction, whose rollback could orphan photos.
     *  Throws ImportCommitBusy while another committer holds the lock. */
    fun recover(): ImportRecoveryResult = locked { recovery.run() }

    /** Throws the failure of staging or of the transaction after the attempt is cleaned; a failed cleanup keeps the marker for recover.
     *  Like recover, it refuses an enclosing transaction and throws ImportCommitBusy while another committer holds the lock. */
    fun commit(plan: ImportCommitPlan, imageBytes: (String) -> ByteArray?): ImportCommitOutcome = locked { commitLocked(plan, imageBytes) }

    /** Runs [block] under this process's claim on the lock file beside the marker directory, then under a non-blocking exclusive FileLock
     *  on it. The claim refuses a second committer of this process before it opens a channel, because on some systems closing any channel
     *  of a file releases every lock of this JVM on it. Both come before the probe transaction, so a busy committer reads no database. */
    private fun <T> locked(block: () -> T): T {
        if (!claimed.add(lockFile)) throw ImportCommitBusy(lockFile)
        return try {
            Files.createDirectories(lockFile.parent)
            beforeLockOpen()
            FileChannel.open(lockFile, CREATE, WRITE, NOFOLLOW_LINKS).use { channel -> // closing the channel releases the lock
                channel.tryLock() ?: throw ImportCommitBusy(lockFile) // null: another process holds the lock
                var outermost = false // afterCommit runs at once only in an outermost transaction; a closed probe leaves an enclosing one whole
                db.transaction { afterCommit { outermost = true } }
                check(outermost) { "recover and commit refuse an enclosing transaction" }
                block()
            }
        } finally {
            claimed.remove(lockFile)
        }
    }

    /** The body of commit under the lock. It runs the private recovery path: the public recover would meet this call's claim. */
    private fun commitLocked(plan: ImportCommitPlan, imageBytes: (String) -> ByteArray?): ImportCommitOutcome {
        recovery.run().retained.let { check(it.isEmpty()) { "unresolved import attempts block a commit: $it" } }
        // A read-only recheck before any file is written; the writer rechecks again inside its own transaction.
        db.transactionWithResult { recheckImportContext(db, plan) }?.let { return ImportCommitOutcome.Rejected(it) }
        val ids = ImportDraftIds(uuid.next(), plan.photos.map { uuid.next() })
        try {
            staging.stage(plan, ids.inspectionId, ids.photoIds, imageBytes)
            afterStage()
            writer.write(plan, ids)
        } catch (failure: Throwable) {
            // The receipt decides, as in recovery: a failure after the commit (a query listener) keeps the committed draft and photos.
            val cleaned = runCatching {
                val committed = db.reportInterchangeQueries.selectImportReceiptByInspection(ids.inspectionId).executeAsOneOrNull() != null
                (if (committed) recovery.clearAttempt(ids.inspectionId) else recovery.discard(ImportCommitMarker(plan.propertyId, ids.inspectionId, plan.sourceSha256, ids.photoIds))) &&
                    NoFollowLeafDeletion.delete(markerDir, "${ids.inspectionId}.import.tmp")
            }.onFailure(failure::addSuppressed).getOrDefault(false)
            if (failure is ImportLiveRejected && cleaned) return ImportCommitOutcome.Rejected(failure.code)
            throw failure
        }
        // The draft has committed: a clear that fails leaves the attempt files to the next recover.
        runCatching { recovery.clearAttempt(ids.inspectionId) }
        return ImportCommitOutcome.Committed(ids.inspectionId)
    }

    private companion object {
        /** The lock files that a committer of this process holds. */
        val claimed: MutableSet<Path> = ConcurrentHashMap.newKeySet()
    }
}
