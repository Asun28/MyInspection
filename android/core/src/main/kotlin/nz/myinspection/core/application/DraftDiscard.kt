package nz.myinspection.core.application

import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase

/** One discard that Undo can restore while its window is open. Equality is identity: each discard has its own token. */
class DiscardToken(val inspectionId: String, val propertyId: String, val discardedAt: Long)

/** WINDOW_ENDED: 6 s passed, a later discard ended the window, the process ended, or the property has another draft. FAILED: the user can try again. */
enum class RestoreResult { RESTORED, WINDOW_ENDED, FAILED }

/**
 * Discard and restore of a draft (context/DESIGN.md, draft discard contract). The process holds one instance, and its
 * one open window lives only in memory: a later discard replaces it, as the second action of `undo-snackbar` commits the first.
 * Every discard and restore runs under [lock] of that instance. [clock] stamps the rows; the window is timed on the
 * monotonic [elapsed], so a change of the wall clock does not move it.
 */
class DraftDiscard(private val db: MyInspectionDatabase, private val clock: ClockMs, private val elapsed: ClockMs) {
    private val lock = Any()
    private var open: DiscardToken? = null
    private var openedAt = 0L

    /** Discards [inspectionId], clears a tenancy baseline that names it and opens its window; null when it is not an active DRAFT. */
    fun discard(inspectionId: String): DiscardToken? = synchronized(lock) {
        val now = clock.nowMs()
        val token = db.transactionWithResult<DiscardToken?> {
            if (db.inspectionQueries.discardDraft(deleted_at = now, id = inspectionId).value != 1L) return@transactionWithResult null
            db.tenancyQueries.clearDiscardedBaseline(updated_at = now, inspection_id = inspectionId)
            DiscardToken(inspectionId, db.inspectionQueries.selectById(inspectionId).executeAsOne().property_id, now)
        } ?: return null
        token.also { open = it; openedAt = elapsed.nowMs() }
    }

    /** Restores the draft of [token] and the baseline of an Ingoing draft while its window is open. FAILED keeps the window open; any other result ends it. */
    fun restore(token: DiscardToken): RestoreResult = synchronized(lock) {
        if (open !== token) return RestoreResult.WINDOW_ENDED
        val result = if (elapsed.nowMs() - openedAt >= 6_000) RestoreResult.WINDOW_ENDED else try {
            db.transactionWithResult {
                val now = clock.nowMs()
                if (db.inspectionQueries.restoreDiscardedDraft(updated_at = now, id = token.inspectionId, deleted_at = token.discardedAt).value != 1L) return@transactionWithResult RestoreResult.WINDOW_ENDED
                val tenancy = db.inspectionQueries.selectById(token.inspectionId).executeAsOne().tenancy_id
                if (tenancy != null) db.tenancyQueries.assignInitialIngoingBaseline(baseline_inspection_id = token.inspectionId, updated_at = now, id = tenancy)
                RestoreResult.RESTORED
            }
        } catch (e: Exception) {
            return RestoreResult.FAILED
        }
        open = null
        result
    }

    /**
     * Runs [create], which saves a new draft of [propertyId], under the same lock. Returns null without running it while the property
     * holds an active draft. The window of the property ends only if a draft of the property exists once [create] returns.
     */
    fun <T : Any> create(propertyId: String, create: () -> T): T? = synchronized(lock) {
        if (hasDraft(propertyId)) return null
        create().also { if (open?.propertyId == propertyId && hasDraft(propertyId)) open = null }
    }

    /** Runs [change] of the room counts of [propertyId] under the same lock. Null without running it while [restore] can bring back a draft of the property, which would lack a new room. */
    fun <T : Any> changeRooms(propertyId: String, change: () -> T): T? = synchronized(lock) {
        if (open?.propertyId == propertyId && elapsed.nowMs() - openedAt < 6_000 && !hasDraft(propertyId)) null else change()
    }

    /**
     * Soft-deletes the active photos of each discarded draft whose window has ended, and returns their number. The draft
     * of the open window keeps its photos. A file goes later, through `OrphanedAssetCleanup`, once no active photo names it.
     */
    fun removeEndedDiscardPhotos(): Int = synchronized(lock) {
        val kept = open?.takeIf { elapsed.nowMs() - openedAt < 6_000 }?.inspectionId
        val now = clock.nowMs()
        db.transactionWithResult {
            db.inspectionQueries.selectDiscardedDrafts().executeAsList().filter { it.id != kept }.sumOf { draft ->
                activePhotos(db, draft.id).count { db.photoQueries.softDelete(deleted_at = now, id = it.id).value == 1L }
            }
        }
    }

    private fun hasDraft(propertyId: String) = db.inspectionQueries.selectDraftByProperty(propertyId).executeAsList().isNotEmpty()
}
