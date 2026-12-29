package nz.myinspection.core.report

import java.util.Collections
import nz.myinspection.core.model.InspectionItemSnapshot
import nz.myinspection.core.model.InspectionSnapshot
import nz.myinspection.core.model.PhotoSnapshot

enum class Audience { LANDLORD, TENANT }

enum class Urgency { LOW, MEDIUM, HIGH }

/** A fixed text of a report: English always, and a translation under its language tag where there is one. */
class ReportText(val en: String, translations: Map<String, String> = emptyMap()) {
    constructor(en: String, zh: String) : this(en, mapOf("zh" to zh))

    val translations: Map<String, String> = Collections.unmodifiableMap(LinkedHashMap(translations))

    init {
        require(en.isNotBlank()) { "report text requires English" }
        require(this.translations.none { (tag, text) -> tag.isBlank() || tag == "en" || text.isBlank() }) {
            "a translation requires a text and a language tag other than en"
        }
    }

    /** The text in the language [tag], or the English text where there is no translation. */
    fun text(tag: String): String = translations[tag] ?: en

    override fun equals(other: Any?) = other is ReportText && other.en == en && other.translations == translations
    override fun hashCode() = 31 * en.hashCode() + translations.hashCode()
    override fun toString() = "ReportText(en=$en, translations=$translations)"
}

/** The earlier name of [ReportText], for the call sites that still use it. New code writes [ReportText]. */
typealias BilingualText = ReportText

data class ReportPhoto(
    val id: String,
    val snapshot: PhotoSnapshot,
    val privacy: Boolean,
    val reference: String,
    val capturedAt: Long,
)

data class ReportItem(
    val id: String,
    val snapshot: InspectionItemSnapshot,
    val label: BilingualText,
    val photos: List<ReportPhoto> = emptyList(),
)

data class ReportRoom(
    val id: String,
    val label: BilingualText,
    val items: List<ReportItem>,
    val photos: List<ReportPhoto> = emptyList(),
)

data class StatusDefinition(
    val status: String,
    val label: BilingualText,
    val description: BilingualText,
)

data class ReportSupplement(val reference: String, val text: String)

data class ReportRemediation(
    val itemId: String,
    val urgency: Urgency,
    val text: BilingualText,
)

/**
 * Read-only report projection layered over the frozen canonical snapshot. Presentation identifiers,
 * labels and privacy flags are deliberately outside the canonical hash domain.
 */
data class ReportSnapshot(
    val canonical: InspectionSnapshot,
    val tenancyReference: String?,
    val rooms: List<ReportRoom>,
    val statusDefinitions: List<StatusDefinition>,
    val supplements: List<ReportSupplement> = emptyList(),
    val remediations: List<ReportRemediation> = emptyList(),
)

data class ReportOptions(val includePrivacyPhotos: Boolean = false)

data class MeasuredText(
    val lines: List<String>,
    val lineHeightMm: Int,
    val metricSnapshot: TextMetricSnapshot,
) {
    init {
        require(lines.isNotEmpty() && lines.none { it.isEmpty() }) { "measured text requires non-empty lines" }
        require(lineHeightMm > 0) { "measured text requires a positive line height" }
    }
}

/**
 * Wraps text to a column and reports the resulting lines and line height in millimetres.
 * The explicit request language and returned snapshot bind measurement evidence to the selected profile.
 *
 * Preconditions the composer relies on and checks at `compose` entry:
 * - every returned line fits `widthMm`, so the composer may draw a line without re-measuring it;
 * - `lineHeightMm` is small enough that the composer's own fixed text (the report disclaimer)
 *   still fits one page body. A fixed text is never split across pages, so a line height above that
 *   bound makes every report ungenerable rather than merely ugly.
 */
fun interface TextMeasurer {
    fun measure(text: String, language: TextLanguage, style: TextStyle, widthMm: Int): MeasuredText
}

/** [LABEL] is the name of an item or of a status, over its own [BODY] lines. */
enum class TextStyle { TITLE, LABEL, BODY, CAPTION }

val REPORT_DISCLAIMER = BilingualText(
    en = "This report is for general reference only. " +
        "This report records visible conditions at the inspection time. It is not legal, building, engineering, " +
        "property, health or safety advice. Requirements and standards may change. Consult appropriately licensed " +
        "professionals before acting.",
    zh = "本报告仅供一般参考。本报告仅记录检查时可见的状况，不构成法律、建筑、工程、物业、健康或安全建议。要求和标准可能变化，" +
        "采取行动前请咨询具备相应执照的专业人士。",
)
