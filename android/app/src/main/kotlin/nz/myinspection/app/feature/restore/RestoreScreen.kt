package nz.myinspection.app.feature.restore

import android.content.*
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.time.ZoneId
import kotlinx.coroutines.*
import nz.myinspection.app.feature.backup.*
import nz.myinspection.app.feature.restore.RestoreRun.State
import nz.myinspection.app.ui.theme.*

/** The page `RESTORE_TASK`: choose a backup, enter its password, check it, read what the restore does, and confirm with a typed word. The picker of Android opens with the page. [onClose] runs if the user cancels it before a choice, and if the user goes to make a backup first.
 *  The window is secure (SensitiveSurfacePolicy, BACKUP_PASSWORD and RESTORE_PREFLIGHT). A check goes on when the page goes, and a good backup waits for its return. */
@Composable
fun RestoreScreen(run: RestoreRun, backup: BackupRun, scroll: ScrollState = rememberScrollState(), onClose: () -> Unit) = Column(Modifier.verticalScroll(scroll).padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp)) {
    val form = rememberSaveable(saver = RestoreForm.Saver) { RestoreForm() }
    val preflight = remember { RestorePreflight(ZoneId.systemDefault()) }
    var isPickerDue by rememberSaveable { mutableStateOf(run.state == State.Closed()) }
    var noPicker by remember { mutableStateOf(false) }
    val documents = LocalContext.current.contentResolver; val window = LocalActivity.current?.window
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        form.answer(uri?.toString()); if (uri == null && form.isBlank(run.state)) onClose()
    }
    LaunchedEffect(form.waiting) { form.waiting?.let { form.named(it, documents.nameOf(Uri.parse(it.uri))) } } // the provider can answer late, and a later choice ends this read
    fun pick() { noPicker = try { form.pick { picker.launch(arrayOf("*/*")) }; false } catch (_: ActivityNotFoundException) { true } } // each type, because Android knows none for a .mibk file
    LaunchedEffect(Unit) { if (isPickerDue) { isPickerDue = false; pick() } }
    DisposableEffect(window) { window?.addFlags(FLAG_SECURE); onDispose { form.clear(); window?.clearFlags(FLAG_SECURE) } }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { form.isRevealed = false } // before the stop, so that no old frame shows the entry after the return
    val isInFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isInFront) { if (!isInFront) form.isRevealed = false } // the overview of the apps shows this page live and does not pause it; the question hides the entry too
    var isAsking by remember { mutableStateOf(false) }
    BackHandler(form.entered.text.isNotEmpty()) { isAsking = true }
    if (isAsking) FieldLedgerAlertDialog(BackupTexts.DISCARD_QUESTION, BackupTexts.DISCARD_LOSS, BackupTexts.DISCARD, onConfirm = onClose, onCancel = { isAsking = false })
    when (val state = run.state) {
        is State.Closed -> {
            val problem = form.problem(state); val steps = form.steps(state)
            (RestoreTexts.closed(problem, state.filesStay) + listOfNotNull(RestoreTexts.NO_PICKER.takeIf { noPicker })).forEach { Said(it, MaterialTheme.colorScheme.error) }
            if (steps.first() == RestoreStep.FILE) FieldLedgerPrimaryButton(::pick) { Text(problem?.next?.takeIf { it == RestoreStep.FILE }?.label ?: RestoreTexts.CHOOSE) }
            else {
                Text(RestoreTexts.document(form.name))
                OutlinedSecureTextField(form.entered, Modifier.fillMaxWidth(), label = { Text(RestoreTexts.ENTRY) }, isError = problem?.next == RestoreStep.PASSWORD,
                    supportingText = problem?.next?.takeIf { it == RestoreStep.PASSWORD }?.let { { Text(it.label) } }, textObfuscationMode = if (form.isRevealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden)
                TextButton({ form.isRevealed = !form.isRevealed }, Modifier.heightIn(min = 48.dp)) { Text(if (form.isRevealed) "Hide" else "Show") }
                FieldLedgerPrimaryButton({ form.check(run::check) }, enabled = form.entered.text.isNotEmpty() && form.waiting == null) { Text(steps.first().takeIf { it == RestoreStep.AGAIN }?.label ?: RestoreTexts.CHECK) }
                steps.drop(1).forEach { FieldLedgerSecondaryButton(::pick) { Text(it.label) } } // another document, also without a problem
            }
        }
        State.Checking -> { Said(RestoreTexts.CHECKING); FieldLedgerSecondaryButton(run::cancel) { Text("Cancel") } }
        State.Cancelling -> Said(RestoreTexts.CANCELLING)
        is State.Ready -> {
            var asked by remember { mutableIntStateOf(0) }
            val focus = LocalFocusManager.current
            LaunchedEffect(asked) { if (state.problem != null) scroll.scrollTo(0) } // the reason stands at the start, and a request can be refused before the page shows that it asks. An entry with the focus would pull the page back, so the tap takes the focus away
            RestoreTexts.closed(state.problem, filesStay = false).forEach { Said(it, MaterialTheme.colorScheme.error) }
            preflight.lines(state).forEachIndexed { at, line -> if (at == 0) Said(line) else Text(line) }
            FieldLedgerSecondaryButton(onClose) { Text(RestorePreflight.BACK_UP_FIRST) } // the good backup waits
            preflight.latest(backup.state)?.let { Said(it, MaterialTheme.colorScheme.error) }
            val word = remember(state.backup, backup.state.phase == null) { TextFieldState() } // in no saved form, so that no word of an earlier process or backup confirms this one, and none from before the end of a new backup
            OutlinedTextField(word, Modifier.fillMaxWidth(), label = { Text(RestorePreflight.TYPE_THE_WORD) }, lineLimits = TextFieldLineLimits.SingleLine)
            FieldLedgerDestructiveButton({ if (preflight.canReplace(word.text, backup.state)) { focus.clearFocus(); word.clearText(); asked++; run.commit() } }, enabled = preflight.canReplace(word.text, backup.state)) { Text(RestorePreflight.REPLACE) }
            FieldLedgerSecondaryButton(run::cancel) { Text("Cancel") }
        }
        State.Committing -> { BackHandler {}; Said(RestorePreflight.IN_PROGRESS) } // no way back: the process ends, or the backup is ready again with a problem
    }
}

/** The name of the document [uri], or null if its provider gives none. */
private suspend fun ContentResolver.nameOf(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching { query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()
}

/** A line that a screen reader announces when it comes. */
@Composable
private fun Said(line: String, color: Color = Color.Unspecified) = Text(line, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color)
