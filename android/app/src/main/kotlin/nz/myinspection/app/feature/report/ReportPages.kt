package nz.myinspection.app.feature.report

import kotlinx.coroutines.CoroutineScope
import nz.myinspection.core.report.Audience

/** The reports of one finished inspection, kept after the user left the place that shows them. When they open it again, it shows a run that goes on, or how it ended. */
class ReportPage(scope: CoroutineScope, make: suspend (Audience) -> ReportState) {
    private val handOffs = Audience.entries.associateWith { HandOffState() }
    /** The start of a run drops the agreement of its audience, because the user agreed for an earlier report. */
    val reports = ReportMaking(scope) { handOff(it).reset(); make(it) }
    /** The choice of the user when the reports were last on the screen. */
    var audience = Audience.LANDLORD

    /** Each audience has its own report, and so its own agreement. */
    fun handOff(audience: Audience) = handOffs.getValue(audience)
}

/** One [ReportPage] for each inspection, until the process ends. It holds no activity, and only core knows which reports are stored. [scope] outlives each page and runs on the main thread. Use it there too. */
class ReportPages(private val scope: CoroutineScope, private val make: suspend (String, Audience) -> ReportState) {
    private val pages = mutableMapOf<String, ReportPage>()

    fun of(id: String) = pages.getOrPut(id) { ReportPage(scope) { make(id, it) } }
}
