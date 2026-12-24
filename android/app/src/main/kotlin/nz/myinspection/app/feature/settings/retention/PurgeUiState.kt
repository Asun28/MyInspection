package nz.myinspection.app.feature.settings.retention

import nz.myinspection.core.retention.ContactPurgeRejected
import nz.myinspection.core.retention.ContactRetentionState
import nz.myinspection.core.retention.TenancyRetentionStatus

/**
 * The one running or last clear, held by the caller of [RetentionSettingsScreen] through a recreation of the screen.
 * `onPurge` sets [InProgress] before it returns. A success sets [Idle] together with the reloaded rows, and a failure sets [Failed].
 */
sealed interface PurgeUiState {
    data object Idle : PurgeUiState
    data object InProgress : PurgeUiState

    /** [rejection] is null for a failure that core did not reject. */
    data class Failed(val rejection: ContactPurgeRejected?) : PurgeUiState
}

/** What the open dialog shows. While [busy], no control works: core does not stop, so a closed dialog would mislead. */
data class ClearDialogUi(val busy: Boolean, val confirmEnabled: Boolean, val message: String?)

/** [confirmed] is true after a confirm in this dialog. Without it, a failure belongs to an earlier dialog and stays hidden. */
fun clearDialogUi(purge: PurgeUiState, match: ConfirmationState, confirmed: Boolean): ClearDialogUi =
    ClearDialogUi(busy = false, confirmEnabled = match == ConfirmationState.MATCHED, message = null)

/** The name in the title of the open dialog, or null when no dialog is open. Only in [PurgeUiState.Idle] does a reload close it. */
fun openClearDialog(pendingId: String?, statuses: List<TenancyRetentionStatus>, purge: PurgeUiState): String? =
    statuses.firstOrNull { it.tenancyId == pendingId && it.state != ContactRetentionState.PURGED }?.let(::tenancyLabel)

/** Not the exception message, which holds the tenancy id. */
fun purgeFailureText(rejection: ContactPurgeRejected?): String = "Contact info was not cleared. Try again."
