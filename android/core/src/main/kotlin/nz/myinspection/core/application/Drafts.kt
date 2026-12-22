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

/** Starts the draft of a property (context/DESIGN.md, draft discard contract). Blocking: call it off the main thread. */
interface Drafts {
    /** Saves a new draft with [photoPolicy] through the one DraftDiscard of the assembly. A missing property or template throws. */
    fun start(type: String, propertyId: String, tenancyId: String?, templateVersionId: String, scheduledAt: Long,
              photoPolicy: ItemPhotoPolicy): DraftStart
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
}

/** The draft commands of this assembly. Every instance uses the one DraftDiscard that the assembly holds. */
fun ApplicationAssembly.drafts(): Drafts = DraftsCommand(this)
