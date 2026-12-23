package nz.myinspection.app

import nz.myinspection.app.platform.composition.AppServices
import nz.myinspection.app.platform.composition.CompositionResult

/** What the root of the app shows. */
sealed interface RootState {
    data object Opening : RootState
    /** A recovery task did not complete, so the records stay closed. */
    data object Maintenance : RootState
    data class Host(val services: AppServices) : RootState
}

@Suppress("UNUSED_PARAMETER")
internal fun rootStateOf(result: CompositionResult): RootState = RootState.Opening
