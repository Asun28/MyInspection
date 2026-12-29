package nz.myinspection.app.feature.report

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.*
import kotlinx.coroutines.*
import nz.myinspection.app.feature.inspection.Announced
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.report.Audience

/** The page `REPORT_EXPORT` of the finished inspection that [read] gives. The user chooses the reader of the report, and one action runs [make].
 * The page retains it, so it holds no activity, and a run goes on when the user leaves. One text has the focus: the state of the report, or the title before the first run. */
@Composable
fun ReportScreen(read: suspend () -> FinishedInspection?, make: suspend (Audience) -> ReportState, onClose: () -> Unit) = Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    var inspection by remember { mutableStateOf<FinishedInspection?>(null) }
    var tries by remember { mutableIntStateOf(1) }
    var reads by remember { mutableIntStateOf(0) } // the try whose read has ended
    var audience by rememberSaveable { mutableStateOf(Audience.LANDLORD) }
    val reports = retain { ReportMaking(CoroutineScope(Dispatchers.Main), make) }
    var runs by remember { mutableIntStateOf(0) } // a second failure can come within one frame, and it takes the focus too
    LaunchedEffect(tries) { inspection = read(); reads = tries }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        if (inspection == null && reads == tries) Announced("Couldn’t open the inspection on this device.", MaterialTheme.colorScheme.error)
        inspection?.let { shown ->
            if (Audience.entries.all { reports.stateOf(it) == null }) Announced("Inspection finished") else Text("Inspection finished", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text("${shown.title}\n${shown.address}\n${DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(Instant.ofEpochMilli(shown.scheduledAt).atZone(ZoneId.systemDefault()))}\nIts ratings, notes and photos are read-only on this device.")
            FieldLedgerRadioGroup("Report for", null, remember { FocusRequester() }, listOf("Landlord report" to Audience.LANDLORD, "Tenant report" to Audience.TENANT), audience) { if (!reports.isRunning) audience = it }
            Text(if (audience == Audience.LANDLORD) "It names wear or damage and counts the pending repairs." else "It leaves out wear or damage and pending repairs, and it has a place for signatures.")
            key(audience, runs) { when (val state = reports.stateOf(audience)) {
                null -> {}
                ReportState.Generating -> Announced("Generating report…", more = "This can take a few minutes. You can’t change the choice until it ends.")
                is ReportState.Ready -> Announced("Report ready", more = state.details)
                is ReportState.Failed -> Announced("Report not created", if (state.canRetry) MaterialTheme.colorScheme.error else LocalContentColor.current, more = state.problem)
            } }
        }
    }
    if (inspection == null) { if (reads == tries) FieldLedgerPrimaryButton({ tries++ }) { Text("Try again") } } else reports.actionFor(audience)?.let { FieldLedgerPrimaryButton({ reports.run(audience); runs++ }) { Text(it) } }
    FieldLedgerSecondaryButton(onClose, Modifier.padding(bottom = 8.dp)) { Text("Open property") }
}
