package nz.myinspection.app.feature.report

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.report.Audience.*

class ReportPagesTest {
    @Test
    fun `the reports that the user opens again show the run and the hand-off that went on, and no other inspection does`() {
        val made = CompletableDeferred<ReportState>(); val left = CompletableDeferred<String>(); val asked = mutableListOf<String>()
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val pages = ReportPages(scope) { id, audience -> asked += "$id $audience"; if (id == "a") made.await() else awaitCancellation() }
        fun shown(id: String) = pages.of(id).run { listOf(reports.stateOf(LANDLORD), reports.stateOf(TENANT), handOff(LANDLORD).message, handOff(TENANT).message) }

        pages.of("a").apply { audience = TENANT; reports.run(TENANT) }
        assertEquals<List<Any?>>(listOf(null, ReportState.Generating, null, null), shown("a"))
        made.complete(ReportState.Ready("PDF"))
        pages.of("a").handOff(TENANT).isAgreed = true
        scope.launch { pages.of("a").handOff(TENANT).run { left.await() } }
        assertEquals(listOf(true, false), listOf(TENANT, LANDLORD).map { pages.of("a").handOff(it).isBusy })
        left.complete("text")

        assertEquals<List<Any?>>(listOf(null, ReportState.Ready("PDF"), null, "text"), shown("a"))
        assertEquals(listOf<Any?>(null, null, null, null), shown("b"))
        assertEquals(listOf(TENANT, LANDLORD), listOf("a", "b").map { pages.of(it).audience })
        assertEquals(listOf("a TENANT"), asked)

        pages.of("b").apply { listOf(LANDLORD, TENANT).forEach { handOff(it).isAgreed = true }; reports.run(LANDLORD) }
        assertEquals(listOf(false, true), listOf(LANDLORD, TENANT).map { pages.of("b").handOff(it).isAgreed }, "a run needs a new agreement from its start, and the other audience keeps its own")
    }
}
