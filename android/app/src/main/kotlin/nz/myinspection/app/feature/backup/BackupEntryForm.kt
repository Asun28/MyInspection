package nz.myinspection.app.feature.backup

import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import nz.myinspection.app.ui.theme.FieldLedgerAlertDialog
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton

/** The two entries of [form]. [onReady] runs when they give a password. While they show, the window is secure (SensitiveSurfacePolicy, BACKUP_PASSWORD), and when they go, the form is empty. */
@Composable
fun BackupEntryForm(form: BackupPasswordForm, onReady: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val window = LocalActivity.current?.window
    var isChecked by remember { mutableStateOf(false) }
    DisposableEffect(window, form) {
        window?.addFlags(FLAG_SECURE)
        onDispose { form.clear(); window?.clearFlags(FLAG_SECURE) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { form.revealed = false } // before the stop, so that no old frame shows them after the return
    val isInFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isInFront) { if (!isInFront) form.revealed = false } // the overview of the apps shows this page live and does not pause it; the question hides them too
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var isAsking by remember { mutableStateOf(false) }
    var isDiscarded by remember { mutableStateOf(false) }
    BackHandler(form.asksBeforeExit) { isAsking = true }
    LaunchedEffect(isDiscarded) { if (isDiscarded) back?.onBackPressed() } // the form is empty and the handler above is off, so this Back leaves the page
    if (isAsking) FieldLedgerAlertDialog(BackupTexts.DISCARD_QUESTION, BackupTexts.DISCARD_LOSS, BackupTexts.DISCARD,
        onConfirm = { isAsking = false; form.clear(); isDiscarded = true }, onCancel = { isAsking = false })
    val problem = form.problem.takeIf { isChecked }
    Text(BackupTexts.NO_RECOVERY)
    Entry(form.entered, form.revealed, BackupTexts.FIRST_ENTRY, problem.takeIf { it == PasswordProblem.EMPTY })
    Entry(form.repeated, form.revealed, BackupTexts.SECOND_ENTRY, problem.takeIf { it == PasswordProblem.DIFFERENT }, Modifier.onFocusChanged { if (!it.isFocused && form.repeated.text.isNotEmpty()) isChecked = true })
    TextButton({ form.revealed = !form.revealed }, Modifier.heightIn(min = 48.dp)) { Text(if (form.revealed) "Hide" else "Show") }
    FieldLedgerPrimaryButton({ isChecked = true; if (form.problem == null) onReady() }) { Text(BackupTexts.CHOOSE) }
}

@Composable
private fun Entry(text: TextFieldState, isRevealed: Boolean, label: String, problem: PasswordProblem?, modifier: Modifier = Modifier) =
    OutlinedSecureTextField(text, modifier.fillMaxWidth(), label = { Text(label) }, isError = problem != null, supportingText = problem?.let { { Text(BackupTexts.problem(it)) } },
        textObfuscationMode = if (isRevealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden)
