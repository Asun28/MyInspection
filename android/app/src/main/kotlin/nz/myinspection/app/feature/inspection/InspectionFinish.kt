package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.finalize.FinalizeOutcome

/** The answer of core to `Finish inspection`. Core checks more than the gaps that Review lists, so [INCOMPLETE] can also follow a review without missing evidence. */
enum class FinishResult(val problem: String?) {
    FINISHED(null), INCOMPLETE("This inspection still needs evidence, so it is not finished. Check each room, and then try again."),
    FAILED("Couldn’t confirm that the inspection is finished. Try again.")
}

/** Finalizes the inspection [id]. An inspection that is already finalized counts as finished, because an earlier call can commit and then fail. Blocking. */
fun InspectionFinalizer.finish(id: String): FinishResult = try {
    when ((finalize(id) as? FinalizeCommandOutcome.Ran)?.outcome) {
        is FinalizeOutcome.Finalized, FinalizeOutcome.RejectedAlreadyFinalized -> FinishResult.FINISHED
        is FinalizeOutcome.RejectedIncomplete -> FinishResult.INCOMPLETE
        FinalizeOutcome.RejectedNotFound, null -> FinishResult.FAILED
    }
} catch (e: Throwable) { // the rollback of the database library is no Exception, and it comes here after a transaction that could not start
    FinishResult.FAILED
}

/** The finish of one open Review page. It holds no activity, and [scope] must outlive the page. [finish] gives FAILED when it fails; it does not throw. */
class InspectionFinish(private val scope: CoroutineScope, private val finish: suspend () -> FinishResult) {
    var isRunning by mutableStateOf(false)
        private set
    /** The result of the last run that ended, also while the next one runs. Null before the first. */
    var result by mutableStateOf<FinishResult?>(null)
        private set

    /** The number of runs that ended. A second failure within one frame changes only this value for the page. */
    var ended by mutableIntStateOf(0)
        private set

    /** Finishes the inspection when Review lists no [missing] item. Does nothing during a run and after a finish. After a refusal or a failure it can run again. */
    fun run(missing: Int) {
        if (isRunning || missing > 0 || result == FinishResult.FINISHED) return
        isRunning = true
        scope.launch { result = finish(); ended++; isRunning = false }
    }
}
