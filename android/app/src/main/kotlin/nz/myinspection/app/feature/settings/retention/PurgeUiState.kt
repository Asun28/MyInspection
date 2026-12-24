package nz.myinspection.app.feature.settings.retention

import nz.myinspection.core.retention.CONTACT_RETENTION_MONTHS
import nz.myinspection.core.retention.ContactPurgeRejected
import nz.myinspection.core.retention.ContactRetentionState
import nz.myinspection.core.retention.TenancyRetentionStatus

/**
 * The one running or last clear, held by the caller of [RetentionSettingsScreen] through a recreation of the screen.
 * `onPurge` sets [InProgress] before it returns. A success sets [Idle] together with the reloaded rows, and a failure sets [Failed], with null when core did not reject the clear.
 */
sealed interface PurgeUiState {
    data object Idle : PurgeUiState
    data object InProgress : PurgeUiState
    data class Failed(val rejection: ContactPurgeRejected?) : PurgeUiState
}

/** What the open dialog shows. While [busy], no control works: core does not stop, so a closed dialog would mislead. */
data class ClearDialogUi(val busy: Boolean, val confirmEnabled: Boolean, val message: String?)

/** [confirmed] is true after a confirm in this dialog. Without it, a failure belongs to an earlier dialog and stays hidden. */
fun clearDialogUi(purge: PurgeUiState, match: ConfirmationState, confirmed: Boolean): ClearDialogUi = ClearDialogUi(
    busy = purge is PurgeUiState.InProgress,
    confirmEnabled = purge !is PurgeUiState.InProgress && match == ConfirmationState.MATCHED,
    message = when (purge) {
        PurgeUiState.Idle -> null
        PurgeUiState.InProgress -> "Clearing contact info"
        is PurgeUiState.Failed -> if (confirmed) purgeFailureText(purge.rejection) else null
    },
)

/** The name in the title of the open dialog, or null when no dialog is open. Only in [PurgeUiState.Idle] does a reload close it. */
fun openClearDialog(pendingId: String?, statuses: List<TenancyRetentionStatus>, purge: PurgeUiState): String? {
    if (pendingId == null) return null
    val status = statuses.firstOrNull { it.tenancyId == pendingId }
    if (purge == PurgeUiState.Idle && (status == null || status.state == ContactRetentionState.PURGED)) return null
    return status?.let(::tenancyLabel) ?: "Tenancy ${pendingId.take(8)}"
}

/** Not the exception message, which holds the tenancy id. */
fun purgeFailureText(rejection: ContactPurgeRejected?): String = when (rejection) {
    null -> "Contact info was not cleared. Try again."
    is ContactPurgeRejected.TenancyNotFound -> "Contact info was not cleared. This tenancy is no longer on record."
    is ContactPurgeRejected.TenancyNotEnded -> "Contact info was not cleared. This tenancy has no end date yet."
    is ContactPurgeRejected.RetentionPeriodNotElapsed -> "Contact info was not cleared. $CONTACT_RETENTION_MONTHS months have not passed since this tenancy ended."
    is ContactPurgeRejected.AlreadyPurged -> "Contact info for this tenancy was already cleared."
}
