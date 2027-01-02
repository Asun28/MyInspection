package nz.myinspection.app.feature.inspection

import nz.myinspection.core.defaults.*
import nz.myinspection.core.history.*

/** Compare mode of one open inspection. [selected] holds the ids of one or two earlier inspections, the one that was chosen first in front. It is empty only when core lists none. */
data class CompareChoice(val isOn: Boolean, val layout: CompareLayout, val selected: List<String>) {
    /** The choice after a tap on the chip of [id]. A third one takes the place of the one that was chosen first, and the last one stays. */
    fun tap(id: String): CompareChoice = copy(selected = if (id !in selected) (selected + id).takeLast(2) else (selected - id).ifEmpty { selected })

    /** The choice with only the inspections that core still lists in [earlier]. Without one of them the selection is the first one for [type] again, and without any inspection in the list the mode is off. */
    fun within(type: String, earlier: List<EarlierInspection>): CompareChoice {
        val left = selected.filter { id -> earlier.any { it.inspectionId == id } }
        return copy(isOn = isOn && earlier.isNotEmpty(), selected = left.ifEmpty { first(type, earlier) })
    }

    /** The layout for a region of [widthDp] with [gapDp] between two panes. Side by side needs 144 dp for each earlier pane and for the new one. [layout] keeps its value. */
    fun shown(widthDp: Float, gapDp: Float): CompareLayout =
        if ((widthDp - selected.size * gapDp) / (selected.size + 1) < 144) CompareLayout.STACKED else layout
}

/** The first choice for an inspection of [type], with [earlier] in the order of core, newest first. */
fun startCompare(type: String, earlier: List<EarlierInspection>, defaults: CaptureDefaults): CompareChoice =
    CompareChoice(defaults.startWithCompare && earlier.isNotEmpty(), defaults.compareLayout, first(type, earlier))

/** The baseline of an Exit inspection, when [earlier] has it, and else the newest earlier inspection. */
private fun first(type: String, earlier: List<EarlierInspection>): List<String> =
    listOfNotNull((baseline(type, earlier) ?: earlier.firstOrNull())?.inspectionId)

private fun baseline(type: String, earlier: List<EarlierInspection>) = earlier.find { type == "EXIT" && it.relation == EarlierRelation.BASELINE }

/** What the compare bar says when an Exit inspection has earlier inspections and none of them is its baseline. */
fun baselineNotice(type: String, earlier: List<EarlierInspection>): String? =
    "No baseline for this tenancy".takeIf { type == "EXIT" && earlier.isNotEmpty() && baseline(type, earlier) == null }
