package nz.myinspection.core.application

import nz.myinspection.core.finalize.CompletenessPort
import nz.myinspection.core.finalize.DbCompletenessChecker
import nz.myinspection.core.finalize.FinalizeInspectionUseCase
import nz.myinspection.core.finalize.FinalizeOutcome

/** Result of the finalize command. */
sealed interface FinalizeCommandOutcome {
    /** The finalize rule ran and returned [outcome]. */
    data class Ran(val outcome: FinalizeOutcome) : FinalizeCommandOutcome

    /** The draft recheck refused the inspection for [reason]; nothing was written. */
    data class Rejected(val reason: DraftRejection) : FinalizeCommandOutcome

    /** The assembly is retired; nothing was written. */
    data object Unavailable : FinalizeCommandOutcome
}

/** Finalizes a draft inspection. The assembly supplies the time and the rule computes the hash. */
interface InspectionFinalizer {
    fun finalize(inspectionId: String): FinalizeCommandOutcome
}

/** Carries a recheck rejection out of the command transaction, which rolls it back. */
private class DraftRefused(val reason: DraftRejection) : RuntimeException(reason.name)

/**
 * Runs [recheckDraft] and then [FinalizeInspectionUseCase] in one transaction on the assembly database and clock.
 * The transaction result is [FinalizeOutcome], because a rollback value of the nested rule is returned by this
 * outermost transaction; [FinalizeCommandOutcome.Ran] is wrapped outside it.
 */
internal class FinalizeCommandUseCase(
    private val assembly: ApplicationAssembly,
    private val completeness: CompletenessPort = DbCompletenessChecker(assembly.database),
) : InspectionFinalizer {
    override fun finalize(inspectionId: String): FinalizeCommandOutcome {
        val db = assembly.database
        val rule = FinalizeInspectionUseCase(db, completeness, assembly.clock)
        val written = try {
            assembly.gatedWrite {
                db.transactionWithResult<FinalizeOutcome> {
                    recheckDraft(db, inspectionId, null)?.let { throw DraftRefused(it) }
                    rule.finalize(inspectionId)
                }
            }
        } catch (refused: DraftRefused) {
            return when (refused.reason) {
                DraftRejection.NOT_FOUND -> FinalizeCommandOutcome.Ran(FinalizeOutcome.RejectedNotFound)
                DraftRejection.FINALIZED -> FinalizeCommandOutcome.Ran(FinalizeOutcome.RejectedAlreadyFinalized)
                else -> FinalizeCommandOutcome.Rejected(refused.reason)
            }
        }
        return when (written) {
            is GatedWrite.Done -> FinalizeCommandOutcome.Ran(written.value)
            GatedWrite.Closed -> FinalizeCommandOutcome.Unavailable
        }
    }
}

/** The finalize command of this assembly; it takes only an inspection id. */
fun ApplicationAssembly.finalizer(): InspectionFinalizer = FinalizeCommandUseCase(this)
