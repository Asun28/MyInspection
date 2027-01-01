package nz.myinspection.app.feature.report

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.report.ReportState.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.Audience.*

class ReportActionsTest {
    @Test
    fun `the page has Open as its one action, and the sheet has every way out with Open first`() {
        assertEquals(listOf(HandOff.OPEN), waysOut(isSheet = false))
        assertEquals(HandOff.entries.toSet(), waysOut(isSheet = true).toSet())
        assertEquals(HandOff.OPEN, waysOut(isSheet = true).first())
    }

    @Test
    fun `a report that core refuses is not ready any more, and the page makes it again only after a tap`() = runBlocking {
        val runs = mutableListOf<Audience>(); val handOff = HandOffState().apply { isAgreed = true }
        val reports = ReportMaking(CoroutineScope(Dispatchers.Unconfined)) { runs += it; if (it == TENANT) Ready("PDF") else Failed("damaged") }.apply { run(LANDLORD); run(TENANT) }
        val message = handOffInFront({ true }, { reports.forget(TENANT) }, { null }) { _: String -> fail("no other app opens") }
        assertEquals("The app couldn’t verify the report again, so no other app opened.", message)
        assertEquals(listOf(null, "Generate PDF"), listOf(reports.stateOf(TENANT), reports.actionFor(TENANT)))
        assertEquals(Failed("damaged"), reports.stateOf(LANDLORD), "the other audience stays")
        assertNull(reports.back(TENANT, handOff, HandOff.OPEN)) // an app that opened before closes now
        assertEquals(listOf(LANDLORD, TENANT), runs)
        reports.run(TENANT) // the tap on Generate PDF
        assertEquals(listOf(LANDLORD, TENANT, TENANT), runs)
    }

    @Test
    fun `the choice of the other audience and back keeps the agreement and the message of the first one`() = runBlocking {
        val page = ReportPage(this) { Ready("PDF") }
        page.handOff(TENANT).apply { isAgreed = true; run { "text" } }
        assertEquals(listOf(false to null, true to "text"), listOf(LANDLORD, TENANT).map { page.handOff(it).isAgreed to page.handOff(it).message })
    }
}
