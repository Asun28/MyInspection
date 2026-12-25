package nz.myinspection.core.report

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val REPORT_TIME: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.ENGLISH).withZone(ZoneId.of("Pacific/Auckland"))

/** The zone of every time of a report. A report states it once. */
internal const val REPORT_TIME_ZONE = "New Zealand time"

/**
 * The text of every time that the PDF plan and the HTML report print: the New Zealand day and time in English, for example 22 Dec 2026, 09:00.
 * Renderers must never print raw epoch milliseconds.
 */
internal fun reportTime(epochMillis: Long): String = REPORT_TIME.format(Instant.ofEpochMilli(epochMillis))
