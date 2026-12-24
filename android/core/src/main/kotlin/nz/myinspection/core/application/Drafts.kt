package nz.myinspection.core.application

import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.capture.ItemPhotoPolicy

/** The result of [Drafts.start]. */
sealed interface DraftStart {
    data class Started(val inspectionId: String) : DraftStart
    /** The property holds an active draft; nothing was written. */
    data object Exists : DraftStart
    /** The assembly is retired; nothing was written. */
    data object Unavailable : DraftStart
}

/** The result of [Drafts.discard]. */
sealed interface DiscardOutcome {
    /** The draft is discarded; [token] restores it while its Undo window is open. */
    data class Discarded(val token: DiscardToken) : DiscardOutcome
    /** The inspection is not an active draft; nothing was written. */
    data object NotDraft : DiscardOutcome
    /** The assembly is retired; nothing was written. */
    data object Unavailable : DiscardOutcome
}

/** Starts, finds, discards and restores the draft of a property (context/DESIGN.md, draft discard contract). Blocking: call it off the main thread. */
interface Drafts {
    /** Saves a new draft with [photoPolicy] through the one DraftDiscard of the assembly. A missing property or template throws. */
    fun start(type: String, propertyId: String, tenancyId: String?, templateVersionId: String, scheduledAt: Long,
              photoPolicy: ItemPhotoPolicy): DraftStart

    /** The id of the active draft of [propertyId], or null. */
    fun activeDraft(propertyId: String): String?

    /** Discards the active draft [inspectionId] and opens its Undo window, which ends the window of an earlier discard. */
    fun discard(inspectionId: String): DiscardOutcome

    /** Restores the draft of [token] while its Undo window is open. A retired assembly returns WINDOW_ENDED and writes nothing. */
    fun restore(token: DiscardToken): RestoreResult

    /** The counts of [inspectionId] that the discard dialog states. */
    fun counts(inspectionId: String): DraftCounts
}

internal class DraftsCommand(private val assembly: ApplicationAssembly) : Drafts {
    private val repository = InspectionRepository(assembly.database, assembly.ids, assembly.clock)

    override fun start(type: String, propertyId: String, tenancyId: String?, templateVersionId: String, scheduledAt: Long,
                       photoPolicy: ItemPhotoPolicy): DraftStart = when (val write = assembly.gatedWrite {
        assembly.draftDiscard.create(propertyId) {
            repository.createInspection(type, propertyId, tenancyId, templateVersionId, scheduledAt, photoPolicy = photoPolicy).inspectionId
        }
    }) {
        is GatedWrite.Done -> write.value?.let { DraftStart.Started(it) } ?: DraftStart.Exists
        GatedWrite.Closed -> DraftStart.Unavailable
    }

    override fun activeDraft(propertyId: String): String? =
        assembly.database.inspectionQueries.selectDraftByProperty(propertyId).executeAsList().firstOrNull()?.id

    override fun discard(inspectionId: String): DiscardOutcome =
        when (val write = assembly.gatedWrite { assembly.draftDiscard.discard(inspectionId) }) {
            is GatedWrite.Done -> write.value?.let { DiscardOutcome.Discarded(it) } ?: DiscardOutcome.NotDraft
            GatedWrite.Closed -> DiscardOutcome.Unavailable
        }

    override fun restore(token: DiscardToken): RestoreResult =
        when (val write = assembly.gatedWrite { assembly.draftDiscard.restore(token) }) {
            is GatedWrite.Done -> write.value
            GatedWrite.Closed -> RestoreResult.WINDOW_ENDED
        }

    override fun counts(inspectionId: String): DraftCounts = draftCounts(assembly.database, inspectionId)
}

/** The draft commands of this assembly. Every instance uses the one DraftDiscard that the assembly holds. */
fun ApplicationAssembly.drafts(): Drafts = DraftsCommand(this)
