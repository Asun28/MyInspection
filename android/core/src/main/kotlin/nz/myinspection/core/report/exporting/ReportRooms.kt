package nz.myinspection.core.report.exporting

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.report.ReportRoom

internal class ReportRooms(private val db: MyInspectionDatabase) {
    fun of(inspectionId: String, templateId: String): List<ReportRoom> = emptyList()
}
