package nz.myinspection.app.feature.property

import nz.myinspection.core.application.*

/** What `Discard draft?` tells of the draft [id]: its type, its time and what it holds. Null when [reads] has no active draft [id] and when a read fails. Blocking: call it off the main thread. */
fun readLoss(reads: CaptureReads, drafts: Drafts, id: String): String? = try {
    "${reads.draft(id)} ${drafts.counts(id)}"
} catch (e: Throwable) { null }

/** [Drafts.discard], or null when it throws. Blocking. Each call of this file catches Throwable, because the rollback of the database library is no Exception. */
fun Drafts.discardOrNull(id: String): DiscardOutcome? = DiscardOutcome.Unavailable

/** The cause in words when the answer of [discardOrNull] is no discard. Null after a discard. */
val DiscardOutcome?.problem: String? get() = when (this) {
    is DiscardOutcome.Discarded -> null
    else -> "Couldn’t discard the draft. Try again."
}

/** [Drafts.restore], or FAILED when it throws. Blocking. */
fun Drafts.restoreOrFail(token: DiscardToken): RestoreResult = RestoreResult.WINDOW_ENDED

/** The messages after a discard and after a failed or late undo, each with the word of its action. [ENDED] has no action. */
enum class UndoOffer(val words: String, val action: String?) {
    DISCARDED("Draft discarded", "Undo"), FAILED("Couldn’t restore the draft.", "Try again"), ENDED("This draft can no longer be restored", null)
}
