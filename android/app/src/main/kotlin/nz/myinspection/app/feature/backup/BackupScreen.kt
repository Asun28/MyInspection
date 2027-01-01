package nz.myinspection.app.feature.backup

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nz.myinspection.app.feature.restore.RestoreTexts
import nz.myinspection.app.ui.theme.FieldLedgerAlertDialog
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.app.ui.theme.FieldLedgerSecondaryButton
import nz.myinspection.core.application.BackupStatus

/** The page `BACKUP_SETTINGS`: its two permanent rows, and what a backup holds. AppHost gives the two services of the app, and all other wiring of the feature is in here. */
@Composable
fun BackupScreen(run: BackupRun, status: BackupStatus, onRestore: (() -> Unit)? = null) = Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp)) {
    val context = LocalContext.current.applicationContext
    val health = remember { BackupHealth(ZoneId.systemDefault()) }
    val shown = run.state
    var last by remember { mutableStateOf<LastBackup?>(null) }
    var tries by remember { mutableIntStateOf(1) }
    val form = remember { BackupPasswordForm() } // never saved: Android can write a saved state to the disk
    var isEntering by remember { mutableStateOf(false) }
    var isLeaving by remember { mutableStateOf(false) } // the question before the page Restore
    var refused by remember { mutableStateOf(emptyList<String>()) }
    val scope = rememberCoroutineScope()
    val one = remember { OnePicker() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) one.answered() else scope.launch {
            one.open {} // a new activity has a new guard, and this answer is not handled yet
            val document = withContext(Dispatchers.IO) { context.contentResolver.backupDocument(uri) }
            val problem = startBackup(isInAppFolder(document.uri, context.packageName), form) { run.start(document, it) }
            refused = problem?.let { listOf(BackupTexts.start(it), BackupTexts.unused(document.name)) }.orEmpty()
            isEntering = problem != null
            one.answered()
        }
    }
    LaunchedEffect(tries, shown.phase == null) { last = withContext(Dispatchers.IO) { readLastBackup(status, BackupDetailsStore.from(context)) } } // the end of a run can bring a new backup; until the answer the old one stays
    Facts(BackupTexts.LAST_VERIFIED, last?.let(health::lastVerified).orEmpty())
    if (last == LastBackup.Failed) FieldLedgerSecondaryButton({ tries++ }) { Text("Try again") }
    Facts(BackupTexts.LATEST_ATTEMPT, health.latestAttempt(shown), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    refused.forEach { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error) }
    health.action(shown)?.let { action ->
        if (isEntering) BackupEntryForm(form) {
            refused = try { one.open { picker.launch(backupFileName(System.currentTimeMillis(), ZoneId.systemDefault())) }; emptyList() } catch (_: ActivityNotFoundException) { listOf(BackupTexts.start(StartProblem.NO_PICKER)) }
        }
        else FieldLedgerPrimaryButton({ isEntering = true }) { Text(action) }
    }
    Facts(BackupTexts.CONTENT, BackupTexts.CONTENTS)
    onRestore?.let { open -> FieldLedgerSecondaryButton({ if (form.asksBeforeExit) isLeaving = true else open() }) { Text(RestoreTexts.OPEN) } } // null until the app has the page Restore
    if (isLeaving) FieldLedgerAlertDialog(BackupTexts.DISCARD_QUESTION, BackupTexts.DISCARD_LOSS, BackupTexts.DISCARD, onConfirm = { isLeaving = false; form.clear(); onRestore?.invoke() }, onCancel = { isLeaving = false })
}

/** A heading with its [lines]. [first] goes to the first line, for example so that a new phase is announced and the other lines are not. */
@Composable
private fun Facts(title: String, lines: List<String>, first: Modifier = Modifier) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    lines.forEachIndexed { at, line -> Text(line, if (at == 0) first else Modifier) }
}
