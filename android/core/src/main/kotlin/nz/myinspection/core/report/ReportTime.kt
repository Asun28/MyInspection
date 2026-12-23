package nz.myinspection.core.report

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val REPORT_TIME: DateTimeFormatter =
    DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssx").withZone(ZoneId.of("Pacific/Auckland"))

/**
 * The text of every time that the PDF plan and the HTML report print: New Zealand time with its offset, independent of the locale.
 * Renderers must never print raw epoch milliseconds.
 */
internal fun reportTime(epochMillis: Long): String = REPORT_TIME.format(Instant.ofEpochMilli(epochMillis))
