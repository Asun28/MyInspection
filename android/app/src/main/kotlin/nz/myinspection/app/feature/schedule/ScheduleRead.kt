package nz.myinspection.app.feature.schedule

import java.time.Instant
import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.schedule.FinalizedInspection
import nz.myinspection.core.schedule.InspectionScheduleType
import nz.myinspection.core.schedule.ScheduleAdvice
import nz.myinspection.core.schedule.SchedulePlanner

/** The result of [readSchedule]. */
sealed interface ScheduleRead {
    /** The read failed. It is not an empty schedule. */
    data object Failed : ScheduleRead
    data class Loaded(val occurrences: List<ScheduleOccurrence>) : ScheduleRead
}

/**
 * One occurrence for each active property, with the inspection type that recurs for it: Routine for a rental, Annual for
 * an owner-occupied property (docs/inspection-app-requirements.md, section 3). The earliest due date comes first. The
 * properties without a due date follow in the order of core, which is by address. Blocking: call it off the main thread.
 */
fun readSchedule(properties: Properties, history: History, planner: SchedulePlanner = SchedulePlanner()): ScheduleRead = try {
    val occurrences = properties.all().map { property ->
        val type = if (property.kind == PropertyKind.RENTAL) InspectionScheduleType.ROUTINE else InspectionScheduleType.ANNUAL
        val past = history.pastInspections(property.id).filter { it.type == type.name }
            .map { FinalizedInspection(property.id, type, Instant.ofEpochMilli(it.finalizedAt)) }
        ScheduleOccurrence(property.id, property.address, type, planner.nextDue(property.id, type, past))
    }
    ScheduleRead.Loaded(occurrences.sortedWith(compareBy(nullsLast<Instant>()) { (it.advice as? ScheduleAdvice.Due)?.dueAt }))
} catch (e: Exception) {
    ScheduleRead.Failed
}
