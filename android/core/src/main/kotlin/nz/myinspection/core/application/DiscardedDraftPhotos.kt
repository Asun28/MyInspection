package nz.myinspection.core.application

/** The photos of discarded drafts. Blocking: call it off the main thread. */
fun interface DiscardedDraftPhotos {
    /** Soft-deletes the photos of each discarded draft whose Undo window has ended, and returns their number: 0 when the assembly is retired. */
    fun removeEnded(): Int
}

/** The photos of the discarded drafts of this assembly. It uses the one DraftDiscard, because only that instance knows the open Undo window. */
fun ApplicationAssembly.discardedDraftPhotos(): DiscardedDraftPhotos = DiscardedDraftPhotos {
    (gatedWrite { draftDiscard.removeEndedDiscardPhotos() } as? GatedWrite.Done)?.value ?: 0
}
