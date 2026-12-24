package nz.myinspection.core.report.exporting

import nz.myinspection.core.report.ReportText
import nz.myinspection.core.report.StatusDefinition

/** Stub for the RED run: the key is the name, and the glossary is empty. */
object ReportWording {
    @Suppress("UNUSED_PARAMETER")
    fun room(key: String, number: Long?): ReportText = ReportText(key)

    @Suppress("UNUSED_PARAMETER")
    fun glossary(type: String): List<StatusDefinition> = emptyList()
}
