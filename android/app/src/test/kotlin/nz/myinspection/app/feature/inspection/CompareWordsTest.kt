package nz.myinspection.app.feature.inspection

import java.lang.reflect.Proxy
import kotlin.test.*
import nz.myinspection.app.feature.report.shownTime
import nz.myinspection.core.application.History
import nz.myinspection.core.history.*

/** What compare mode says about an earlier inspection and about a pane without a photo. */
class CompareWordsTest {
    @Test
    fun `each label has the relation that core names and the time of its inspection`() {
        val labels = EarlierRelation.entries.mapIndexed { day, relation -> EarlierInspection("a", "ROUTINE", day * 86_400_000L, relation).label }
        assertEquals(listOf("Previous", "Baseline", "Earlier").mapIndexed { day, word -> "$word · ${shownTime(day * 86_400_000L)}" }, labels)
    }

    @Test
    fun `each pane without a photo says why for its room or its item, and a read that fails gives a failed pane`() {
        fun words(stableId: String?) = PaneOutcome.entries.map { EarlierPane(it, null, null).words(stableId) }
        assertEquals(listOf(null, "No matching room", "No earlier photo for this room", "This photo is archived.", "Couldn’t load this photo."), words(null))
        assertEquals(listOf(null, "No matching item", "No earlier photo for this item", "This photo is archived.", "Couldn’t load this photo."), words("oven"))
        for (stableId in listOf("oven", null)) {
            fun pane(read: () -> EarlierPane) = (Proxy.newProxyInstance(javaClass.classLoader, arrayOf(History::class.java)) { _, method, args ->
                assertEquals(listOf("pane", "r", stableId, "a"), listOf(method.name, *args)); read()
            } as History).paneOrFailed("r", stableId, "a")
            val marked = EarlierPane(PaneOutcome.READY, "p", "path", hasTenantBelongings = true)
            assertEquals(listOf(marked, EarlierPane(PaneOutcome.FAILED, null, null)), listOf(pane { marked }, pane { error("disk") }))
        }
    }
}
