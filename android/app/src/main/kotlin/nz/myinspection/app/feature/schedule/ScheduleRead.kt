package nz.myinspection.app.feature.schedule

import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties
import nz.myinspection.core.schedule.SchedulePlanner

/** The result of [readSchedule]. */
sealed interface ScheduleRead {
    /** The read failed. It is not an empty schedule. */
    data object Failed : ScheduleRead
    data class Loaded(val occurrences: List<ScheduleOccurrence>) : ScheduleRead
}

fun readSchedule(properties: Properties, history: History, planner: SchedulePlanner = SchedulePlanner()): ScheduleRead =
    ScheduleRead.Loaded(emptyList())
