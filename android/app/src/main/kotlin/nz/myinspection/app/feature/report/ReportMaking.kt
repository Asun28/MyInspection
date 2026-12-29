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

/** Makes the PDF of the finished inspection [id] for [audience] in Medium quality, or takes the stored one. Blocking, for a minute or more. */
fun ReportExports.make(id: String, audience: Audience): ReportState = try {
    when (val outcome = exportPdf(id, audience, PdfExportQuality.MEDIUM)) {
        is Made -> ready(outcome.artifact.byteSize)
        is AlreadyThere -> ready(outcome.artifact.byteSize)
        TakenByEarlier -> ReportState.Failed("No report was created, because the app can’t use its record of an earlier report.")
        NotFinalized -> ReportState.Failed("This inspection isn’t finished on this device, so it has no report.")
        RowsDamaged -> ReportState.Failed("The stored data of this inspection is damaged, so no report was created.")
        is PhotosMissing -> ReportState.Failed("No report was created, because the files of these photos are missing on this device: ${outcome.references.joinToString()}.")
        is PhotosChanged -> ReportState.Failed("No report was created, because the files of these photos changed after the app stored them: ${outcome.references.joinToString()}.")
        NoSpace -> ReportState.Failed("There isn’t enough free space on this device for the report. Free some space, and then try again.", canRetry = true)
        Unavailable -> ReportState.Failed("The app can’t save a report now. Close the app, open it again, and then try again.", canRetry = true)
    }
} catch (e: Throwable) { // a large photo can end the memory, and that is no Exception
    ReportState.Failed("Couldn’t create the report. Try again.", canRetry = true)
}

private fun ready(bytes: Long) = ReportState.Ready("PDF, Medium quality, ${String.format(Locale.ENGLISH, "%.1f", maxOf(bytes / 1e6, 0.1))} MB. It is stored in this app on this device.")

/** The reports of one open page: one run at a time, and one report for each audience. It holds no activity. [scope] outlives the page and runs on the main thread. [make] blocks no thread and does not throw. */
class ReportMaking(private val scope: CoroutineScope, private val make: suspend (Audience) -> ReportState) {
    private val states = mutableStateMapOf<Audience, ReportState>()
    /** Stays true when a report leaves [states], so [back] does not make that report again without a tap. */
    var hasRun = false; private set
    val isRunning: Boolean get() = ReportState.Generating in states.values

    /** Null before the first run for [audience]. */
    fun stateOf(audience: Audience): ReportState? = states[audience]

    /** The label of the one action for [audience]. Null during a run, for a report that is ready, and when a second try gives the same answer. */
    fun actionFor(audience: Audience): String? = when (val state = states[audience]) {
        null -> "Generate PDF"
        is ReportState.Failed -> "Try again".takeIf { state.canRetry }
        else -> null
    }.takeUnless { isRunning }

    /** Core gives the report of [audience] no longer, so [actionFor] offers to make it again. */
    fun forget(audience: Audience) { states.remove(audience) }

    /**
     * After the return from another app. Gives the action that gets the focus: [last] when the page shows a ready report that the user agreed to hand over, else null.
     * The user can make a new report or choose the other audience while the other app is open, so the return itself agrees to nothing.
     * A page that never made a report, as in a new process, drops the agreement and makes the report of [audience] without a tap. A run or a failure stays as it is.
     */
    fun back(audience: Audience, handOff: HandOffState, last: HandOff): HandOff? {
        if (!hasRun) { handOff.reset(); run(audience) }
        return last.takeIf { handOff.isAgreed && states[audience] is ReportState.Ready }
    }

    /** Makes the report of [audience] when [actionFor] has a label for it. */
    fun run(audience: Audience) {
        if (actionFor(audience) == null) return
        hasRun = true
        states[audience] = ReportState.Generating
        scope.launch { states[audience] = make(audience) }
    }
}
