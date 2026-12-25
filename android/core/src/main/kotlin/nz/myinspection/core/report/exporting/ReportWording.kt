package nz.myinspection.core.report.exporting

import nz.myinspection.core.report.ReportText
import nz.myinspection.core.report.StatusDefinition
import nz.myinspection.core.template.TemplateDomains

/** The printed wording that no table holds: the room names, the status glossary, the words for code names and the signature block of a report. A text can take a translation later. */
object ReportWording {
    private val rooms = mapOf(
        "LOUNGE" to ReportText("Lounge"),
        "KITCHEN-DINING" to ReportText("Kitchen and dining"),
        "BATHROOM" to ReportText("Bathroom"),
        "LAUNDRY" to ReportText("Laundry"),
        "BEDROOM" to ReportText("Bedroom"),
        "GENERAL" to ReportText("Whole property"),
        "EXTERIOR" to ReportText("Exterior"),
        "HALLWAY" to ReportText("Hallway"),
    )

    private val statuses = listOf(
        StatusDefinition("GOOD", ReportText("Good"), ReportText("No issue observed")),
        StatusDefinition("FAIR", ReportText("Fair"), ReportText("Wear is visible")),
        StatusDefinition("POOR", ReportText("Poor"), ReportText("Attention is needed")),
        StatusDefinition("NO_ISSUE", ReportText("No issue"), ReportText("No issue observed")),
        StatusDefinition("MONITOR", ReportText("Monitor"), ReportText("Check again at the next inspection")),
        StatusDefinition("MAINTENANCE_ITEM", ReportText("Maintenance item"), ReportText("Maintenance is needed")),
        StatusDefinition("SIGNIFICANT_DEFECT", ReportText("Significant defect"), ReportText("Attention is needed soon")),
        StatusDefinition("NOT_APPLICABLE", ReportText("Not applicable"), ReportText("This item does not apply")),
    ).associateBy { it.status }

    /** The words for the code names of a report other than the statuses. */
    private val words = mapOf(
        "ROUTINE" to ReportText("Routine"), "INGOING" to ReportText("Ingoing"), "EXIT" to ReportText("Exit"), "ANNUAL" to ReportText("Annual"),
        "LANDLORD" to ReportText("Landlord"), "TENANT" to ReportText("Tenant"), "CAMERA" to ReportText("Camera"), "IMPORTED" to ReportText("Imported"),
        "FAIR_WEAR" to ReportText("Fair wear and tear"), "DAMAGE" to ReportText("Damage"), "UNDETERMINED" to ReportText("Cause not determined"),
        "LOW" to ReportText("Low"), "MEDIUM" to ReportText("Medium"), "HIGH" to ReportText("High"),
        "NATIVE" to ReportText("Recorded in the MyInspection app"), "LEGACY_DOCX_IMPORT" to ReportText("Imported from a Word report"),
    )

    /** The words for a status or for another code name of a report. A code without words prints as itself. */
    fun word(code: String): ReportText = words[code] ?: statuses[code]?.label ?: ReportText(code)

    /** The heading and the fields of the block that the landlord and the tenant fill in by hand on the tenant report. */
    val signatureTitle = ReportText("Agreement and signatures")
    val signatureFields: List<ReportText> =
        listOf("Landlord name", "Landlord signature", "Date signed", "Tenant name", "Tenant signature", "Date signed").map { ReportText(it) }

    /** The name of room [key], with [number] when the inspection has more than one room of that key. A key without a name prints as itself. */
    fun room(key: String, number: Long?): ReportText {
        val name = rooms[key] ?: ReportText(key)
        return if (number == null) name else ReportText("${name.en} $number")
    }

    /** One definition for each status that inspection [type] allows, in the order of [TemplateDomains]. */
    fun glossary(type: String): List<StatusDefinition> =
        requireNotNull(TemplateDomains.allowedStatusesFor(type)) { "unknown inspection type: $type" }.map(statuses::getValue)
}
