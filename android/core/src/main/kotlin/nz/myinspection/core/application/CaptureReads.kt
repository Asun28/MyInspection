package nz.myinspection.core.application

import nz.myinspection.core.capture.*

/** One item of a room: its English text, its stored answer, and the evidence that core still needs for it. */
data class CaptureItem(val stableId: String, val text: String, val allowedStatuses: List<String>, val status: String?, val note: String?,
                       val gaps: List<EvidenceGap>)

/** One room of a draft with its items in template order. */
data class CaptureRoom(val progress: RoomProgress, val items: List<CaptureItem>)

/** A draft inspection with its rooms in walk order. */
data class CaptureDraft(val inspectionId: String, val propertyId: String, val type: String, val scheduledAt: Long,
                        val photoPolicy: ItemPhotoPolicy, val rooms: List<CaptureRoom>)

/** The read of the capture page. Blocking: call it off the main thread. */
fun interface CaptureReads {
    /** The draft [inspectionId] from one database state, or null when the draft recheck of a room save refuses it. */
    fun draft(inspectionId: String): CaptureDraft?
}

/** The capture reads of this assembly. */
fun ApplicationAssembly.captureReads(): CaptureReads = CaptureReads { null }
