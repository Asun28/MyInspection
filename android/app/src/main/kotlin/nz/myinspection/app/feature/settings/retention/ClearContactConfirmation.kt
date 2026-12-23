package nz.myinspection.app.feature.settings.retention

import nz.myinspection.core.retention.TenancyRetentionStatus

/** The word the user types to clear contact info (owner decision on issue #708). It names no person. */
const val CLEAR_CONTACT_TOKEN = "CLEAR"

/** The match states of `confirmation-input` in context/DESIGN.md. */
enum class ConfirmationState { EMPTY, MISMATCH, MATCHED }

/** Compares [typed] with [token], case-sensitive. Spaces around [typed] do not count: a keyboard suggestion adds one. */
fun confirmationState(typed: String, token: String): ConfirmationState = when (typed.trim()) {
    "" -> ConfirmationState.EMPTY
    token -> ConfirmationState.MATCHED
    else -> ConfirmationState.MISMATCH
}

/** The one line under the field. It never repeats the typed text, which can be a tenant name. */
fun mismatchText(state: ConfirmationState): String? =
    if (state == ConfirmationState.MISMATCH) "The text does not match. Type $CLEAR_CONTACT_TOKEN in capital letters." else null

/** Names one tenancy in its row and in the dialog title. `tenant_name` is nullable, so the short id is the fallback. */
fun tenancyLabel(status: TenancyRetentionStatus): String =
    status.tenantName?.takeIf { it.isNotBlank() } ?: "Tenancy ${status.tenancyId.take(8)}"
