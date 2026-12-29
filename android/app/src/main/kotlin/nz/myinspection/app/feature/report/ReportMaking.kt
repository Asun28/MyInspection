package nz.myinspection.app.feature.report

import androidx.compose.runtime.mutableStateMapOf
import java.util.Locale
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.pdf.PdfExportQuality

/** The report of one audience on the page. */
sealed interface ReportState {
    data object Generating : ReportState
    /** The file is stored in this app, and core opened it again and verified it. */
    data class Ready(val details: String) : ReportState
    /** There is no new report. [canRetry] is false when a second try gives the same answer. */
    data class Failed(val problem: String, val canRetry: Boolean = false) : ReportState
}

fun ReportExports.make(id: String, audience: Audience): ReportState = ReportState.Failed("No report.")

class ReportMaking(private val scope: CoroutineScope, private val make: suspend (Audience) -> ReportState) {
    private val states = mutableStateMapOf<Audience, ReportState>()
    val isRunning: Boolean get() = ReportState.Generating in states.values
    fun stateOf(audience: Audience): ReportState? = states[audience]
    fun actionFor(audience: Audience): String? = "Generate PDF"
    fun run(audience: Audience) {
        states[audience] = ReportState.Generating
        scope.launch { states[audience] = make(audience) }
    }
}
