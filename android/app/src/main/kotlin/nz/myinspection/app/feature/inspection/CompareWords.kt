package nz.myinspection.app.feature.inspection

import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.History
import nz.myinspection.core.history.*

/** The relation of the inspection in one word, Earlier when core names none, and its date and time. */
val EarlierInspection.label: String get() {
    val word = when (relation) {
        EarlierRelation.PREVIOUS -> "Previous"
        EarlierRelation.BASELINE -> "Baseline"
        EarlierRelation.NONE -> "Earlier"
    }
    return "$word · ${shownTime(scheduledAt)}"
}

/** The pane of the room [roomId], or of its item [stableId], from the inspection [earlierId]. A read that throws gives a failed pane without a photo. Blocking: call it off the main thread. */
fun History.paneOrFailed(roomId: String, stableId: String?, earlierId: String): EarlierPane =
    try { pane(roomId, stableId, earlierId) } catch (e: Exception) { EarlierPane(PaneOutcome.FAILED, null, null) }

/** What a pane says in place of a photo, for the room when [stableId] is null and else for the item. Null for a photo that can be shown. */
fun EarlierPane.words(stableId: String?): String? {
    val target = if (stableId == null) "room" else "item"
    return when (outcome) {
        PaneOutcome.READY -> null
        PaneOutcome.NO_MATCH -> "No matching $target"
        PaneOutcome.NO_PHOTO -> "No earlier photo for this $target"
        PaneOutcome.ARCHIVED -> "This photo is archived."
        PaneOutcome.FAILED -> "Couldn’t load this photo."
    }
}
