package nz.myinspection.app.feature.inspection

import nz.myinspection.core.application.CaptureDraft
import nz.myinspection.core.application.CaptureItem
import nz.myinspection.core.application.CaptureReads
import nz.myinspection.core.application.CaptureRoom
import nz.myinspection.core.application.RoomSave
import nz.myinspection.core.application.okStatus
import nz.myinspection.core.capture.AdverseStatuses
import nz.myinspection.core.capture.EvidenceGap

/** Reads the draft [id] of a route. A failed read and an inspection that is no draft both give null. Blocking. */
fun readCapture(reads: CaptureReads, id: String?): CaptureDraft? = try {
    id?.let(reads::draft)
} catch (e: Exception) {
    null
}

/** The index of the room [chosen], or without one the first room with a gap, so a resumed draft opens where work remains. */
fun CaptureDraft.roomIndex(chosen: String?): Int =
    rooms.indexOfFirst { it.progress.roomInstanceId == chosen }.takeIf { it >= 0 } ?: firstOpenRoom ?: 0

/** The index of the first room in walk order with a gap, or null when core reports none. */
val CaptureDraft.firstOpenRoom: Int? get() = rooms.indexOfFirst { room -> room.items.any { it.gaps.isNotEmpty() } }.takeIf { it >= 0 }

/** The name of the room in sentence case: BEDROOM 2 reads Bedroom 2. */
val CaptureRoom.name: String get() = sentence(progress.displayLabel)

/** The words for a stored status. The OK status of the inspection type reads OK. */
fun statusWord(type: String, status: String): String = if (status == okStatus(type)) "OK" else sentence(status)

/** What the item still needs, or null when core reports no gap. */
val CaptureItem.missing: String? get() = gaps.joinToString(" · ") {
    when (it) {
        EvidenceGap.STATUS -> "Not rated"
        EvidenceGap.PHOTO -> "Photo needed"
        EvidenceGap.ROOM_PHOTO -> "Room photo needed"
        EvidenceGap.NOTE -> "Note needed"
    }
}.ifEmpty { null }

/** The status of the item in words and what it still needs. */
fun CaptureItem.summary(type: String): String = listOfNotNull(status?.let { statusWord(type, it) }, missing).joinToString(" · ")

/** The statuses behind `Needs attention`, in the order of the template. */
fun CaptureItem.adverse(type: String): List<String> = allowedStatuses.filter { AdverseStatuses.isAdverse(type, it) }

/** The heading for a category of the phrase library. */
fun phraseGroup(category: String): String = when (category) {
    "condition-general" -> "General"
    "hhc" -> "Healthy homes"
    else -> sentence(category.replace('-', ' '))
}

/** Names the item and the room of the failed save [command], and its status, or the note when [isNote]. An item that is not in this draft has no name here. */
fun CaptureDraft.failure(command: RoomSave, isNote: Boolean): String {
    val (id, status) = command.answers.single()
    val room = rooms.find { it.progress.roomInstanceId == command.roomInstanceId }
    val place = room?.items?.find { it.stableId == id }?.let { " for ${it.text} in ${room.name}" }.orEmpty()
    return if (isNote) "Couldn’t save the note$place. Keep recorded note closes the editor and discards any changes not already recorded." else "Couldn’t save ${statusWord(type, status)}$place."
}

/** The exact missing evidence of the inspection, or null when core reports none. A room photo counts once for its room. */
val CaptureDraft.missing: String? get() {
    fun count(gap: EvidenceGap) = rooms.sumOf { room -> room.items.count { gap in it.gaps } }
    val roomPhotos = rooms.count { room -> room.items.any { EvidenceGap.ROOM_PHOTO in it.gaps } }
    return listOf(count(EvidenceGap.STATUS) to "rating", count(EvidenceGap.PHOTO) + roomPhotos to "photo", count(EvidenceGap.NOTE) to "note")
        .filter { (count, _) -> count > 0 }.joinToString(" · ") { (count, word) -> if (count == 1) "1 $word" else "$count ${word}s" }
        .ifEmpty { null }?.plus(" missing")
}

private fun sentence(key: String) = key.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)
