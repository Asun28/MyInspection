package nz.myinspection.app.feature.report

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle.State.RESUMED
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import nz.myinspection.app.feature.inspection.Announced
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.report.Audience

/** The sheet `REPORT_ACTION_SHEET` around a [ReportScreen]. Its content gets a function that is false as soon as the sheet begins to close, because it still moves for a moment. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(onDismiss: () -> Unit, content: @Composable (() -> Boolean) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismiss, Modifier.semantics { paneTitle = "Report actions" }, sheet) { content { sheet.targetValue != SheetValue.Hidden } }
}

/** The page `REPORT_EXPORT` of the finished inspection that [read] gives, or the content of the sheet `REPORT_ACTION_SHEET`. The user chooses the reader of the report, and one action makes it.
 * [kept] outlives both, so a run goes on when the user leaves. One text has the focus: the state of the report, or the title before the first run. The sheet opens on its title, also with a report or without the inspection.
 * [link] gives a link to a new copy of the report for another app. No other app opens while [isOpen] is false. */
@Composable
fun ReportScreen(kept: ReportPage, isSheet: Boolean, isOpen: () -> Boolean, read: suspend () -> FinishedInspection?, link: suspend (FinishedInspection, Audience) -> Uri?, onClose: () -> Unit) = Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    var inspection by remember { mutableStateOf<FinishedInspection?>(null) }
    var tries by remember { mutableIntStateOf(1) }
    var reads by remember { mutableIntStateOf(0) } // the try whose read has ended
    var audience by rememberSaveable { mutableStateOf(kept.audience) }
    SideEffect { kept.audience = audience }
    val reports = kept.reports
    var runs by remember { mutableIntStateOf(0) } // a second failure can come within one frame, and it takes the focus too
    val handOff = kept.handOff(audience)
    val top = remember { FocusRequester() }
    val page = rememberCoroutineScope() // it ends with the page, so no other app opens over another page
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var last by rememberSaveable(audience) { mutableStateOf<HandOff?>(null) } // set only when its app opens, so a second tap beside a hand-off changes nothing
    var focused by remember(handOff) { mutableStateOf<HandOff?>(null) } // the action that has the focus, or gets it
    val otherApp = rememberLauncherForActivityResult(StartActivityForResult()) { focused = last?.let { reports.back(audience, handOff, it) } }
    LaunchedEffect(Unit) { focused = last?.let { reports.back(audience, handOff, it) } } // Home closes the share sheet of Android, so its return can end with the old process or activity
    LaunchedEffect(tries) { inspection = read(); reads = tries }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        if (isSheet) Text("Report actions", Modifier.focusRequester(top).focusable().semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (inspection == null && reads == tries) Announced("Couldn’t open the inspection on this device.", MaterialTheme.colorScheme.error)
        inspection?.let { shown ->
            if (!isSheet) { if (!reports.hasRun) Announced("Inspection finished") else Text("Inspection finished", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }
            Text("${shown.title}\n${shown.address}\n${shownTime(shown.scheduledAt)}\nIts ratings, notes and photos are read-only on this device.")
            FieldLedgerRadioGroup("Report for", null, remember { FocusRequester() }, listOf("Landlord report" to Audience.LANDLORD, "Tenant report" to Audience.TENANT), audience) { if (!reports.isRunning && !handOff.isBusy) audience = it }
            Text(if (audience == Audience.LANDLORD) "It names wear or damage and counts the pending repairs." else "It leaves out wear or damage and pending repairs, and it has a place for signatures.")
            key(audience, runs) { when (val state = reports.stateOf(audience)) {
                null -> {}
                ReportState.Generating -> Announced("Generating report…", more = "This can take a few minutes. You can’t change the choice until it ends.")
                is ReportState.Ready -> Announced("Report ready", more = state.details)
                is ReportState.Failed -> Announced("Report not created", if (state.canRetry) MaterialTheme.colorScheme.error else LocalContentColor.current, more = state.problem)
            } }
            handOff.message?.let { Announced(it) }
            if (reports.stateOf(audience) is ReportState.Ready) ReportActions(handOff, waysOut(isSheet), focused, { focused = it }) { way -> page.launch {
                handOff.run { handOffInFront({ isOpen() && lifecycle.currentState.isAtLeast(RESUMED) }, { reports.forget(audience) }, { link(shown, audience) }) { copy ->
                    try { last = way; otherApp.launch(way.intent(copy)); true } catch (_: ActivityNotFoundException) { false }
                } }
            } }
        }
    }
    if (isSheet && (inspection != null || tries == 1)) LaunchedEffect(reads) { if (focused == null || inspection == null) top.requestFocus() } // the last effect, so what comes with the read does not take the focus from the title, except the action that the user comes back to
    if (inspection == null) { if (reads == tries) FieldLedgerPrimaryButton({ tries++ }) { Text("Try again") } } else reports.actionFor(audience)?.let { FieldLedgerPrimaryButton({ handOff.reset(); reports.run(audience); runs++ }) { Text(it) } }
    FieldLedgerSecondaryButton({ page.cancel(); onClose() }, Modifier.padding(bottom = 8.dp)) { Text(if (isSheet) "Close" else "Open property") } // a copy that is ready before the next frame opens no app
}
