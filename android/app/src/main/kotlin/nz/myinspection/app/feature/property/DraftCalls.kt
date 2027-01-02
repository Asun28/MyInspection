package nz.myinspection.app.feature.property

import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.*

/** What `Discard draft?` tells of the draft [id]: its type, its time and what it holds. Null when [reads] has no active draft [id] and when a read fails. Blocking: call it off the main thread. */
fun readLoss(reads: CaptureReads, drafts: Drafts, id: String): String? = try {
    reads.draft(id)?.let { draft ->
        fun count(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"
        val held = drafts.counts(id)
        "${draft.type.lowercase().replaceFirstChar(Char::uppercase)} inspection of ${shownTime(draft.scheduledAt)} with ${count(held.ratings, "rating")}, ${count(held.photos, "photo")} and ${count(held.notes, "note")}."
    }
} catch (e: Throwable) { null }

/** [Drafts.discard], or null when it throws. Blocking. Each call of this file catches Throwable, because the rollback of the database library is no Exception. */
fun Drafts.discardOrNull(id: String): DiscardOutcome? = try { discard(id) } catch (e: Throwable) { null }

/** The cause in words when the answer of [discardOrNull] is no discard. Null after a discard. */
val DiscardOutcome?.problem: String? get() = when (this) {
    is DiscardOutcome.Discarded -> null
    DiscardOutcome.NotDraft -> "This inspection is no longer a draft."
    DiscardOutcome.Unavailable, null -> "Couldn’t discard the draft. Try again."
}

/** [Drafts.restore], or FAILED when it throws. Blocking. */
fun Drafts.restoreOrFail(token: DiscardToken): RestoreResult = try { restore(token) } catch (e: Throwable) { RestoreResult.FAILED }

/** The messages after a discard and after a failed or late undo, each with the word of its action. [ENDED] has no action. */
enum class UndoOffer(val words: String, val action: String?) {
    DISCARDED("Draft discarded", "Undo"), FAILED("Couldn’t restore the draft.", "Try again"), ENDED("This draft can no longer be restored", null)
}
