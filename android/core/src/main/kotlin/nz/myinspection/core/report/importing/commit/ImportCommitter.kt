package nz.myinspection.core.report.importing.commit

import java.io.File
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

class ImportCommitBusy(message: String) : java.io.IOException(message)

/** Commits a reviewed plan: recovery, a live recheck, every photo staged, then one draft transaction. */
class ImportCommitter internal constructor(
    private val db: MyInspectionDatabase, private val uuid: Uuid7Generator, clock: ClockMs, mediaRoot: File, private val markerDir: File, durableRoot: File,
    encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher, private val afterStage: () -> Unit, beforeReceipt: () -> Unit,
    @Suppress("UNUSED_PARAMETER") beforeLockOpen: () -> Unit = {},
) {
    constructor(db: MyInspectionDatabase, mediaRoot: File, markerDir: File, durableRoot: File, encoder: ImportPhotoEncoder, publisher: ImportPhotoPublisher) :
        this(db, Uuid7Generator(), SystemClockMs, mediaRoot, markerDir, durableRoot, encoder, publisher, {}, {})

    private val recovery = ImportCommitRecovery(db, mediaRoot, markerDir)
    private val staging = ImportMediaStaging(markerDir, durableRoot, mediaRoot, encoder, publisher)
    private val writer = ImportDraftWriter(db, uuid, clock, beforeReceipt)

    /** Resolves every attempt the marker directory records. Refuses an enclosing transaction, whose rollback could orphan photos. */
    fun recover(): ImportRecoveryResult {
        var outermost = false // afterCommit runs at once only in an outermost transaction; a closed probe leaves an enclosing one whole
        db.transaction { afterCommit { outermost = true } }
        check(outermost) { "recover and commit refuse an enclosing transaction" }
        return recovery.run()
    }

    /** Throws the failure of staging or of the transaction after the attempt is cleaned; a failed cleanup keeps the marker for recover.
     *  Like recover, it refuses an enclosing transaction. */
    fun commit(plan: ImportCommitPlan, imageBytes: (String) -> ByteArray?): ImportCommitOutcome {
        recover().retained.let { check(it.isEmpty()) { "unresolved import attempts block a commit: $it" } }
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
}
