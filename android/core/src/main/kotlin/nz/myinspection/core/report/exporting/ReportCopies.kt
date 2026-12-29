package nz.myinspection.core.report.exporting

import java.io.File
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.SystemClockMs

/** RED stub: it always gives nothing. */
class ReportCopies(private val root: File, private val clock: ClockMs = SystemClockMs) {
    fun copy(artifact: VerifiedReportArtifact): File? = null
}
