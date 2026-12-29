package nz.myinspection.app.feature.report

import java.io.IOException
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.report.ReportState.*
import nz.myinspection.core.application.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.Audience.*
import nz.myinspection.core.report.exporting.VerifiedReportArtifact
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

/** The text for each answer of core, and one run at a time. */
class ReportMakingTest {
    /** Only core makes these classes, so the test takes their constructor from the class file. */
    private inline fun <reified T> core(vararg values: Any): T = T::class.java.constructors.single().newInstance(*values) as T
    private fun artifact(bytes: Long) = core<VerifiedReportArtifact>("i", TENANT, MEDIUM, "f", "a".repeat(64), bytes, "reports/x.pdf")

    @Test
    fun `a new and a stored report are ready, and each other answer of core has its own problem`() {
        val asked = mutableSetOf<List<Any>>()
        fun made(answer: () -> ReportExportOutcome) = ReportExports { id, audience, quality -> asked.add(listOf(id, audience, quality)); answer() }.make("i", TENANT)
        assertEquals(Ready("PDF, Medium quality, 5.3 MB. It is stored in this app on this device."), made { core<Made>(artifact(5_260_000)) })
        assertEquals(Ready("PDF, Medium quality, 0.1 MB. It is stored in this app on this device."), made { core<AlreadyThere>(artifact(900)) })
        val photos = listOf("1.R.01", "2.3.01")
        val final = listOf(TakenByEarlier, NotFinalized, RowsDamaged, core<PhotosMissing>(photos), core<PhotosChanged>(photos)).map { made { it } as Failed }
        val passing = listOf(made { NoSpace }, made { Unavailable }, made { throw IOException("write failed: EIO") }, made { throw OutOfMemoryError("Failed to allocate") }).map { it as Failed }
        assertEquals(listOf(false, true), listOf(final, passing).map { failed -> failed.map { it.canRetry }.distinct().single() })
        val words = listOf("an earlier report", "isn’t finished", "is damaged", "missing on this device: 1.R.01, 2.3.01.", "changed after the app stored them: 1.R.01, 2.3.01.", "free space", "open it again", "Couldn’t create", "Couldn’t create")
        for ((failed, text) in (final + passing) zip words) assertContains(failed.problem, text)
        assertEquals<Set<List<Any>>>(setOf(listOf("i", TENANT, MEDIUM)), asked)
    }

    @Test
    fun `after the return from another app only a new process makes a report without a tap, and the agreement counts only for its own report`() {
        val answers = List(4) { CompletableDeferred<ReportState>() }
        val runs = mutableListOf<Pair<Audience, Boolean>>() // with the agreement at the start of the run
        val tenant = HandOffState().apply { isAgreed = true }; val landlord = HandOffState()
        val page = ReportMaking(CoroutineScope(Dispatchers.Unconfined)) { runs += it to (if (it == TENANT) tenant else landlord).isAgreed; answers[runs.size - 1].await() }
        fun back(audience: Audience) = page.back(audience, if (audience == TENANT) tenant else landlord, HandOff.SHARE)
        repeat(2) { assertNull(back(TENANT)) } // nothing is there, and then the run goes on
        assertEquals<List<Any?>>(listOf(TENANT to false, Generating), runs + page.stateOf(TENANT))
        answers[0].complete(Ready("a")); assertNull(back(TENANT), "no agreement for the report of the new process")
        tenant.isAgreed = true; assertEquals(HandOff.SHARE to true, back(TENANT) to tenant.isAgreed)
        assertNull(back(LANDLORD)); assertNull(page.stateOf(LANDLORD)) // the user chose the other audience

        page.run(LANDLORD); answers[1].complete(Failed("full", canRetry = true)); landlord.isAgreed = true
        assertNull(back(LANDLORD)); assertEquals(Failed("full", canRetry = true), page.stateOf(LANDLORD))
        landlord.reset(); page.run(LANDLORD); answers[2].complete(Failed("damaged")); landlord.isAgreed = true // a page resets before a new report
        assertNull(back(LANDLORD)); assertEquals(Failed("damaged"), page.stateOf(LANDLORD))
        assertEquals(HandOff.SHARE, back(TENANT)) // the failure of one audience changes nothing for the other
        tenant.reset(); assertNull(back(TENANT))
        assertEquals(listOf(TENANT, LANDLORD, LANDLORD).map { it to false }, runs)
    }

    @Test
    fun `two taps make one report, one audience waits for the other, and only a failure that can pass runs again`() {
        val answers = List(4) { CompletableDeferred<ReportState>() }
        val runs = mutableListOf<Audience>()
        val page = ReportMaking(CoroutineScope(Dispatchers.Unconfined)) { runs += it; answers[runs.size - 1].await() }
        fun actions() = listOf(LANDLORD, TENANT).map(page::actionFor)
        assertEquals(listOf("Generate PDF", "Generate PDF"), actions())
        repeat(2) { page.run(LANDLORD) }; page.run(TENANT)
        assertEquals(listOf(listOf(LANDLORD), true, Generating, null, listOf(null, null)), listOf(runs, page.isRunning, page.stateOf(LANDLORD), page.stateOf(TENANT), actions()))
        answers[0].complete(Failed("full", canRetry = true)); assertEquals(listOf("Try again", "Generate PDF"), actions())
        page.run(LANDLORD); answers[1].complete(Ready("a")); assertEquals(listOf(null, "Generate PDF"), actions())
        page.run(LANDLORD); page.run(TENANT); answers[2].complete(Failed("gone")); page.run(TENANT)
        assertEquals(listOf(listOf(LANDLORD, LANDLORD, TENANT), false, Ready("a"), Failed("gone"), listOf(null, null)), listOf(runs, page.isRunning, page.stateOf(LANDLORD), page.stateOf(TENANT), actions()))
    }
}
