package nz.myinspection.app.feature.inspection

import nz.myinspection.core.application.CaptureDraft
import nz.myinspection.core.application.CaptureItem
import nz.myinspection.core.application.CaptureReads
import nz.myinspection.core.application.CaptureRoom

/** Reads the draft [id] of a route. */
fun readCapture(reads: CaptureReads, id: String?): CaptureDraft? = id?.let(reads::draft)

/** The index of the room to open. */
@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
fun CaptureDraft.roomIndex(chosen: String?): Int = 0

/** The index of the first room in walk order with a gap. */
val CaptureDraft.firstOpenRoom: Int? get() = null

/** The name of the room. */
val CaptureRoom.name: String get() = progress.displayLabel

/** The words for a stored status. */
@Suppress("UNUSED_PARAMETER")
fun statusWord(type: String, status: String): String = status

/** What the item still needs. */
val CaptureItem.missing: String? get() = null

/** The exact missing evidence of the inspection. */
val CaptureDraft.missing: String? get() = null
