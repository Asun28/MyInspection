package nz.myinspection.app.feature.backup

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
import kotlinx.coroutines.withContext
import nz.myinspection.app.ui.theme.FieldLedgerSecondaryButton
import nz.myinspection.core.application.BackupStatus

/** The page `BACKUP_SETTINGS`: its two permanent rows, and what a backup holds. AppHost gives the two services of the app, and all other wiring of the feature is in here. The page starts no backup yet. */
@Composable
fun BackupScreen(run: BackupRun, status: BackupStatus) = Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(16.dp)) {
    val context = LocalContext.current.applicationContext
    val health = remember { BackupHealth(ZoneId.systemDefault()) }
    val shown = run.state
    var last by remember { mutableStateOf<LastBackup?>(null) }
    var tries by remember { mutableIntStateOf(1) }
    LaunchedEffect(tries, shown.phase == null) { last = withContext(Dispatchers.IO) { readLastBackup(status, BackupDetailsStore.from(context)) } } // the end of a run can bring a new backup; until the answer the old one stays
    Facts(BackupTexts.LAST_VERIFIED, last?.let(health::lastVerified).orEmpty())
    if (last == LastBackup.Failed) FieldLedgerSecondaryButton({ tries++ }) { Text("Try again") }
    Facts(BackupTexts.LATEST_ATTEMPT, health.latestAttempt(shown), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    Facts(BackupTexts.CONTENT, BackupTexts.CONTENTS)
}

/** A heading with its [lines]. [first] goes to the first line, for example so that a new phase is announced and the other lines are not. */
@Composable
private fun Facts(title: String, lines: List<String>, first: Modifier = Modifier) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    lines.forEachIndexed { at, line -> Text(line, if (at == 0) first else Modifier) }
}
