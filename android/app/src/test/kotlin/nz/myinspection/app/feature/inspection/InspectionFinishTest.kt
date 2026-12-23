package nz.myinspection.app.feature.inspection

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.inspection.FinishResult.*
import nz.myinspection.core.application.*
import nz.myinspection.core.finalize.*

/** The one finish of an open Review page, and the answers of core to it. */
class InspectionFinishTest {
    private val refused = FinalizeOutcome.RejectedIncomplete(CompletenessResult(emptyList(), emptyList()))
    /** A core that writes down the id of each call before it answers. */
    private fun core(ids: MutableList<String>, answer: () -> FinalizeCommandOutcome) = object : InspectionFinalizer {
        override fun finalize(inspectionId: String): FinalizeCommandOutcome { ids += inspectionId; return answer() }
    }

    @Test
    fun `two taps make one finish, a failure or a refusal allows the next, and missing evidence or a finished inspection starts none`() {
        val answers = List(3) { CompletableDeferred<FinalizeCommandOutcome>() }
        val ids = mutableListOf<String>()
        var runs = 0
        val page = InspectionFinish(CoroutineScope(Dispatchers.Unconfined)) { val answer = answers[runs++].await(); core(ids) { answer }.finish("i") }
        page.run(1); assertEquals(0, runs)
        repeat(2) { page.run(0) }
        assertEquals(listOf(1, true), listOf(runs, page.isRunning))
        answers[0].complete(FinalizeCommandOutcome.Unavailable); assertEquals(listOf(FAILED, false), listOf(page.result, page.isRunning))
        page.run(0); answers[1].complete(FinalizeCommandOutcome.Ran(refused)); assertEquals(listOf(INCOMPLETE, false), listOf(page.result, page.isRunning))
        page.run(2); assertEquals(2, runs)
        page.run(0); answers[2].complete(FinalizeCommandOutcome.Ran(FinalizeOutcome.RejectedAlreadyFinalized)); page.run(0)
        assertEquals(listOf(3, FINISHED, listOf("i", "i", "i")), listOf(runs, page.result, ids))
    }

    @Test
    fun `an inspection that core has finalized is finished, and each other answer is not`() {
        val ids = mutableListOf<String>()
        val ran = listOf(FinalizeOutcome.Finalized("hash", 1), FinalizeOutcome.RejectedAlreadyFinalized, refused, FinalizeOutcome.RejectedNotFound).map { { FinalizeCommandOutcome.Ran(it) } }
        val others = listOf({ FinalizeCommandOutcome.Unavailable }, { FinalizeCommandOutcome.Rejected(DraftRejection.PROPERTY_INACTIVE) }, { error("disk") })
        assertEquals(listOf(FINISHED, FINISHED, INCOMPLETE, FAILED, FAILED, FAILED, FAILED), (ran + others).map { core(ids, it).finish("i") })
        assertEquals(List(7) { "i" }, ids)
    }
}
