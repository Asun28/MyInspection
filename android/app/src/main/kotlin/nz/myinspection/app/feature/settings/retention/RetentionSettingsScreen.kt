package nz.myinspection.app.feature.settings.retention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.core.retention.CONTACT_RETENTION_MONTHS
import nz.myinspection.core.retention.ContactRetentionState
import nz.myinspection.core.retention.TenancyRetentionStatus

/**
 * 设置页保留区块：展示各活跃 tenancy 的联系方式保留状态 + 到期后一键清理入口。
 *
 * 纯展示 + 本地确认态；真实数据（[nz.myinspection.core.retention.ContactRetentionService]）与导航
 * 入口由调用方注入/挂接——那部分依赖 Activity/DB 生命周期，留给把设置页整体接进 app 的后续任务卡。
 */
@Composable
fun RetentionSettingsScreen(
    statuses: List<TenancyRetentionStatus>,
    purge: PurgeUiState,
    onPurge: (tenancyId: String) -> Unit,
) {
    var pendingPurge by rememberSaveable { mutableStateOf<String?>(null) }

    // One list scrolls everything: at 200% text the explanation alone can be as high as a small phone.
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Tenant contact retention", style = MaterialTheme.typography.titleLarge) }
        item { Text(
            // 第一个数字来自 CONTACT_RETENTION_MONTHS（本 app 的清理策略，可能改）；第二个「12-month
            // minimum」是 RTA s123A 的法定证据保留下限——两个数字今天恰好相同，但含义不同、不应共用
            // 同一处字面量（改本 app 策略不该悄悄改写这句法律事实陈述，反之亦然）。
            "Contact details can be cleared $CONTACT_RETENTION_MONTHS months after a tenancy ends. " +
                "Inspection records, photos and reports are kept indefinitely, independently of this — " +
                "longer than the Residential Tenancies Act's 12-month minimum, since they may still be " +
                "needed as deposit-dispute evidence.",
            style = MaterialTheme.typography.bodyMedium,
        ) }

        if (statuses.isEmpty()) {
            item { Text("No tenancies on record.", style = MaterialTheme.typography.bodyMedium) }
        }

        items(statuses, key = { it.tenancyId }) { status ->
            RetentionRow(status = status, onRequestPurge = { pendingPurge = status.tenancyId })
        }
    }

    // The key keeps text that was saved for one tenancy out of the dialog of another.
    openClearDialog(pendingPurge, statuses, purge)?.let { label -> key(pendingPurge) {
        PurgeConfirmDialog(
            label = label,
            purge = purge,
            onConfirm = { pendingPurge?.let(onPurge) },
            onDismiss = { pendingPurge = null },
        )
    } }
}

@Composable
private fun RetentionRow(status: TenancyRetentionStatus, onRequestPurge: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tenancyLabel(status), style = MaterialTheme.typography.titleMedium)
            Text(statusLabel(status.state), style = MaterialTheme.typography.bodyMedium)
            if (status.isPurgeable) {
                FieldLedgerPrimaryButton(onClick = onRequestPurge) { Text("Clear contact info") }
            }
        }
    }
}

private fun statusLabel(state: ContactRetentionState): String = when (state) {
    ContactRetentionState.ACTIVE_TENANCY -> "Tenancy ongoing — retention not started"
    ContactRetentionState.AWAITING_EXPIRY -> "Within the $CONTACT_RETENTION_MONTHS-month contact retention window"
    ContactRetentionState.PURGEABLE -> "Retention window elapsed — eligible to clear"
    ContactRetentionState.PURGED -> "Contact info cleared"
}

/**
 * Type-to-confirm: the button is enabled only while the field holds [CLEAR_CONTACT_TOKEN]. Core cannot undo a clear, and
 * no second dialog follows. The title names the tenancy, so the instruction and the mismatch line name no person.
 * The title and the actions scroll with the field: at 200% text they alone can fill the height above the keyboard.
 */
@Composable
private fun PurgeConfirmDialog(
    label: String,
    purge: PurgeUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    val match = confirmationState(typed, CLEAR_CONTACT_TOKEN)
    val ui = clearDialogUi(purge, match, confirmed)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Clear contact info for $label?", Modifier.semantics { heading() },
                    AlertDialogDefaults.titleContentColor, style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    "This permanently clears the tenant name and contact details for this tenancy. " +
                        "Inspection records, photos and reports are not affected.",
                )
                Text("Type $CLEAR_CONTACT_TOKEN to confirm.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    enabled = !ui.busy,
                    isError = match == ConfirmationState.MISMATCH,
                    supportingText = mismatchText(match)?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                    singleLine = true,
                )
                ui.message?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TextButton(onClick = onDismiss, enabled = !ui.busy) { Text("Cancel") }
                    Button(
                        onClick = { confirmed = true; onConfirm() },
                        enabled = ui.confirmEnabled,
                        colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError),
                    ) {
                        Text("Clear contact info")
                    }
                }
            }
        },
        confirmButton = {},
        // The dialog takes the keyboard inset itself: by default Android can shift the window and hide the actions.
        properties = DialogProperties(dismissOnBackPress = !ui.busy, dismissOnClickOutside = false, decorFitsSystemWindows = false),
    )
}
