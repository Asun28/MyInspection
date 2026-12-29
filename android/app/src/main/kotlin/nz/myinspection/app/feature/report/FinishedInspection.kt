package nz.myinspection.app.feature.report

import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties

/** What the report page tells of the finished inspection: its type in words, the address of its property and its time. */
data class FinishedInspection(val title: String, val address: String, val scheduledAt: Long)

/** The finalized inspection [id] of an active property. Null for another id and after a failed read. Blocking: call it off the main thread. */
fun readFinished(properties: Properties, history: History, id: String?): FinishedInspection? = try {
    properties.all().firstNotNullOfOrNull { property ->
        history.pastInspections(property.id).find { it.inspectionId == id }
            ?.let { FinishedInspection("${it.type.lowercase().replaceFirstChar(Char::uppercase)} inspection", property.address, it.scheduledAt) }
    }
} catch (e: Exception) {
    null
}
