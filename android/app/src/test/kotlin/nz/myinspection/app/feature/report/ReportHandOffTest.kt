package nz.myinspection.app.feature.report

import java.io.IOException
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.report.Audience.TENANT
import nz.myinspection.core.report.exporting.VerifiedReportArtifact
import nz.myinspection.core.report.pdf.PdfExportQuality.MEDIUM

class ReportHandOffTest {
    /** Only core makes these classes, so the test takes their constructor from the class file. */
    private inline fun <reified T> core(vararg values: Any): T = T::class.java.constructors.single().newInstance(*values) as T

    @Test
    fun `only a report that core verified again leaves the app`() {
        val artifact = core<VerifiedReportArtifact>("i", TENANT, MEDIUM, "f", "a".repeat(64), 9L, "reports/x.pdf")
        val asked = mutableListOf<Any>()
        fun verified(answer: ReportExportOutcome) = ReportExports { id, audience, quality -> asked.add(listOf(id, audience, quality)); answer }.verified("i", TENANT)
        val photos = listOf("1.R.01")
        val refusals = listOf(TakenByEarlier, NotFinalized, RowsDamaged, core<PhotosMissing>(photos), core<PhotosChanged>(photos), NoSpace, Unavailable)
        assertEquals(listOf(artifact, artifact), listOf(core<AlreadyThere>(artifact), core<Made>(artifact)).map(::verified))
        assertEquals(List(7) { null }, refusals.map(::verified))
        assertEquals(List<Any>(9) { listOf("i", TENANT, MEDIUM) }, asked, "each hand-off asks core")
    }

    @Test
    fun `the user hears why no other app got the report`() = runBlocking {
        val started = mutableListOf<String>()
        val start = { link: String -> started += link; true }
        assertNull(handOff({ "a" }, start))
        assertEquals("Android found no app for this PDF. Install an app that opens PDFs, and then try again.", handOff({ "b" }) { false })
        assertEquals("Couldn’t open the other app, so it didn’t get the report.", handOff({ "c" }) { throw SecurityException("not exported") })
        assertEquals("The app couldn’t verify the report again, so no other app opened.", handOff({ null }, start))
        for (failure in listOf(IOException("EIO"), OutOfMemoryError("Failed to allocate")))
            assertEquals("Couldn’t prepare a copy of the report, so no other app opened. Try again.", handOff({ throw failure }, start))
        val texts = mutableListOf<String?>()
        for (end in listOf<() -> String?>({ "d" }, { null }, { throw IOException("EIO") }))
            launch(Dispatchers.Unconfined) { texts += handOff({ currentCoroutineContext().cancel(); end() }, start) } // the user leaves while the app writes the copy
        assertEquals(listOf("a") to emptyList<String?>(), started to texts)
    }
}
