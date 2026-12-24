package nz.myinspection.core.report.exporting

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.report.ReportSnapshot
import nz.myinspection.core.report.content.LegacyImportProvenance

/** The report input of one finalized inspection. [provenance] is null for an inspection that no import made. */
internal class FinalizedReport(val snapshot: ReportSnapshot, val provenance: LegacyImportProvenance?)

/** Reads finalized inspections as report input. */
internal class FinalizedReports(private val db: MyInspectionDatabase) {
    fun read(inspectionId: String): FinalizedReport? = null
}
