package nz.myinspection.app.ui.theme

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** `alert-dialog` of context/DESIGN.md with a destructive action. Cancel has the first focus, Back cancels, and a tap outside does nothing. */
@Composable
fun FieldLedgerAlertDialog(title: String, consequence: String, confirmLabel: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val cancelFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            val colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
            Button(onConfirm, Modifier.heightIn(min = 56.dp), colors = colors) { Text(confirmLabel) }
        },
        modifier = Modifier.semantics { paneTitle = title },
        dismissButton = {
            LaunchedEffect(Unit) { cancelFocus.requestFocus() } // in this slot, so it runs in the window of the dialog
            TextButton(onCancel, Modifier.heightIn(min = 56.dp).focusRequester(cancelFocus)) { Text("Cancel") }
        },
        title = { Text(title, Modifier.semantics { heading() }) },
        text = { Text(consequence, Modifier.verticalScroll(rememberScrollState())) },
        properties = DialogProperties(dismissOnClickOutside = false),
    )
}
