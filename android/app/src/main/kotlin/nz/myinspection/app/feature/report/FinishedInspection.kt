package nz.myinspection.app.feature.report

import java.time.*
import java.time.format.*
import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties
import nz.myinspection.core.history.PastInspection

/** The type of the inspection in words, for example "Routine inspection". */
val PastInspection.title: String get() = "${type.lowercase().replaceFirstChar(Char::uppercase)} inspection"

/** The date and the time of an inspection for the user, in the language and the zone of the device. */
fun shownTime(at: Long): String = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()))

/** What the report page tells of the finished inspection: its type in words, the address of its property and its time. */
data class FinishedInspection(val title: String, val address: String, val scheduledAt: Long)

/** The finalized inspection [id] of an active property. Null for another id and after a failed read. Blocking: call it off the main thread. */
fun readFinished(properties: Properties, history: History, id: String?): FinishedInspection? = try {
    properties.all().firstNotNullOfOrNull { property ->
        history.pastInspections(property.id).find { it.inspectionId == id }
            ?.let { FinishedInspection(it.title, property.address, it.scheduledAt) }
    }
} catch (e: Exception) {
    null
}
