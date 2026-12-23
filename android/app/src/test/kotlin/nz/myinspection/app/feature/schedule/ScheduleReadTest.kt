package nz.myinspection.app.feature.schedule

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.application.PropertySummary
import nz.myinspection.core.history.PastInspection
import nz.myinspection.core.schedule.InspectionScheduleType.ANNUAL
import nz.myinspection.core.schedule.InspectionScheduleType.ROUTINE
import nz.myinspection.core.schedule.ScheduleAdvice

/** The occurrences that the Schedule page shows, from the properties and their finalized inspections. */
class ScheduleReadTest {
    private fun properties(read: () -> List<PropertySummary>) = object : Properties {
        override fun create(address: String, kind: PropertyKind, boardingHouse: Boolean) = error("the schedule creates nothing")
        override fun all() = read()
    }

    private fun history(read: (String) -> List<PastInspection>) = object : History {
        override fun pastInspections(propertyId: String) = read(propertyId)
        override fun earlierInspections(inspectionId: String) = error("not read")
        override fun pane(roomInstanceId: String, stableId: String?, earlierInspectionId: String) = error("not read")
    }

    private fun property(id: String, kind: PropertyKind = PropertyKind.RENTAL) = PropertySummary(id, "$id Street", kind, boardingHouse = false)

    /** Scheduled on 1 January 2026, so a due date that counts from the scheduled day is wrong. */
    private fun past(type: String, finalizedAt: String) =
        PastInspection("$type $finalizedAt", type, Instant.parse("2026-01-01T00:00:00Z").toEpochMilli(), Instant.parse(finalizedAt).toEpochMilli())

    private fun due(id: String, at: String, previous: String) =
        ScheduleOccurrence(id, "$id Street", ROUTINE, ScheduleAdvice.Due(Instant.parse(at), Instant.parse(previous)))

    /** The latest Routine is neither the first nor the last of the list, and its due date lies after the change to daylight saving. */
    @Test
    fun `a rental recurs 13 weeks after its last Routine, an owner-occupied property 12 months after its last Annual`() {
        val pasts = listOf(past("EXIT", "2026-08-03T00:00:00Z"), past("ROUTINE", "2026-02-02T00:00:00Z"), past("ROUTINE", "2026-08-01T00:00:00Z"), past("ROUTINE", "2026-05-04T00:00:00Z"), past("ANNUAL", "2026-06-01T00:00:00Z"))
        val read = readSchedule(properties { listOf(property("a"), property("b", PropertyKind.OWNER_OCCUPIED)) }, history { pasts })
        assertEquals(ScheduleRead.Loaded(listOf(
            due("a", "2026-10-30T23:00:00Z", "2026-08-01T00:00:00Z"),
            ScheduleOccurrence("b", "b Street", ANNUAL, ScheduleAdvice.Due(Instant.parse("2027-06-01T00:00:00Z"), Instant.parse("2026-06-01T00:00:00Z"))),
        )), read)
    }

    @Test
    fun `the earliest due date comes first, then the properties without a date in the order of core`() {
        val last = mapOf("b" to "2026-06-01T00:00:00Z", "d" to "2026-05-04T00:00:00Z")
        val read = readSchedule(properties { listOf("a", "b", "c", "d").map { property(it) } }, history { id -> listOfNotNull(last[id]?.let { past("ROUTINE", it) }) })
        assertEquals(listOf("d", "b", "a", "c"), (read as ScheduleRead.Loaded).occurrences.map { it.propertyId })
        assertEquals(listOf(ScheduleAdvice.FirstInspection, ScheduleAdvice.FirstInspection), read.occurrences.takeLast(2).map { it.advice })
    }

    @Test
    fun `no property gives an empty schedule, and a failed read of either store gives a failure`() {
        assertEquals(ScheduleRead.Loaded(emptyList()), readSchedule(properties { emptyList() }, history { error("no property to read") }))
        assertEquals(ScheduleRead.Failed, readSchedule(properties { error("disk") }, history { emptyList() }))
        assertEquals(ScheduleRead.Failed, readSchedule(properties { listOf(property("a")) }, history { error("disk") }))
    }
}
