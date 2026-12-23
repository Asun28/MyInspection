package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*

/** The answer of core to `Finish inspection`. */
enum class FinishResult { FINISHED, INCOMPLETE, FAILED }

/** Stub of the RED: each answer is a failure. */
fun InspectionFinalizer.finish(id: String): FinishResult = try { finalize(id); FinishResult.FAILED } catch (e: Exception) { FinishResult.FAILED }

/** Stub of the RED: a run starts without a check. */
class InspectionFinish(private val scope: CoroutineScope, private val finish: suspend () -> FinishResult) {
    var isRunning by mutableStateOf(false)
        private set
    var result by mutableStateOf<FinishResult?>(null)
        private set

    fun run(missing: Int) {
        isRunning = true
        scope.launch { result = finish(); isRunning = false }
    }
}
