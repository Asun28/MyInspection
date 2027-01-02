package nz.myinspection.app.feature.inspection

import kotlin.test.*
import nz.myinspection.core.defaults.*
import nz.myinspection.core.defaults.CompareLayout.*
import nz.myinspection.core.history.*
import nz.myinspection.core.history.EarlierRelation.*

/** Which earlier inspections compare mode shows, how it lays them out, and when a baseline is missing. */
class CompareChoiceTest {
    private fun earlier(vararg relations: Pair<String, EarlierRelation>) = relations.map { (id, relation) -> EarlierInspection(id, "ROUTINE", 7, relation) }
    private val list = earlier("c" to PREVIOUS, "b" to BASELINE, "a" to NONE)
    private fun choice(vararg selected: String, isOn: Boolean = true) = CompareChoice(isOn, STACKED, selected.toList())

    @Test
    fun `an Exit starts on its baseline and each other inspection on the newest, with the stored mode and layout`() {
        val on = CaptureDefaults(startWithCompare = true, compareLayout = STACKED)
        assertEquals(listOf("b", "c", "c", "c").map { choice(it) }, listOf("EXIT", "ROUTINE", "INGOING", "ANNUAL").map { startCompare(it, list, on) })
        assertEquals(choice("c"), startCompare("EXIT", earlier("c" to PREVIOUS, "a" to NONE), on))
        assertEquals(CompareChoice(false, SIDE_BY_SIDE, listOf("c")), startCompare("ROUTINE", list, CaptureDefaults()))
        assertEquals(choice(isOn = false), startCompare("EXIT", emptyList(), on))
    }

    @Test
    fun `a third chip takes the place of the first chosen one, and the last chip stays`() {
        val steps = listOf("a", "b", "c", "b", "c", "a").runningFold(choice("c")) { now, id -> now.tap(id) }
        assertEquals(listOf(listOf("c"), listOf("c", "a"), listOf("a", "b"), listOf("b", "c"), listOf("c"), listOf("c"), listOf("c", "a")).map { choice(*it.toTypedArray()) }, steps)
    }

    @Test
    fun `a restored choice keeps what core still lists, starts anew without it, and turns off without a list`() {
        assertEquals(listOf(choice("a", "c"), choice("a"), choice("b"), choice("b", isOn = false)),
            listOf(choice("a", "c"), choice("gone", "a"), choice("gone"), choice("gone", isOn = false)).map { it.within("EXIT", list) })
        assertEquals(choice("c"), choice("gone").within("ROUTINE", list))
        assertEquals(choice(isOn = false), choice("a").within("EXIT", emptyList()))
    }

    @Test
    fun `side by side needs 144 dp for each pane, and stacked stays stacked`() {
        val side = listOf(choice("a"), choice("a", "b")).map { it.copy(layout = SIDE_BY_SIDE) } // two and three panes
        assertEquals(listOf(SIDE_BY_SIDE, SIDE_BY_SIDE), side.zip(listOf(296f, 448f)) { it, width -> it.shown(width, gapDp = 8f) })
        assertEquals(listOf(STACKED, STACKED), side.zip(listOf(295f, 447f)) { it, width -> it.shown(width, gapDp = 8f) })
        assertEquals(STACKED, choice("a").shown(900f, gapDp = 8f))
    }

    @Test
    fun `the bar names a missing baseline of an Exit only`() {
        val without = earlier("c" to PREVIOUS)
        assertEquals(listOf("No baseline for this tenancy", null, null, null), listOf(baselineNotice("EXIT", without), baselineNotice("EXIT", list), baselineNotice("EXIT", emptyList()), baselineNotice("ROUTINE", without)))
    }
}
