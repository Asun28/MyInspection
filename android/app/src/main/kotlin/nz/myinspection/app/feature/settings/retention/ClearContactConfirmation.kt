package nz.myinspection.app.feature.settings.retention

import nz.myinspection.core.retention.TenancyRetentionStatus

/** The word the user types to clear contact info (owner decision on issue #708). It names no person. */
const val CLEAR_CONTACT_TOKEN = "CLEAR"

/** The match states of `confirmation-input` in context/DESIGN.md. */
enum class ConfirmationState { EMPTY, MISMATCH, MATCHED }

// RED stubs: each holds the rule of the current dialog and row.
fun confirmationState(typed: String, token: String): ConfirmationState =
    if (typed == token) ConfirmationState.MATCHED else ConfirmationState.MISMATCH

fun mismatchText(state: ConfirmationState): String? = null

fun tenancyLabel(status: TenancyRetentionStatus): String =
    status.tenantName ?: "Tenancy ${status.tenancyId.take(8)}"
