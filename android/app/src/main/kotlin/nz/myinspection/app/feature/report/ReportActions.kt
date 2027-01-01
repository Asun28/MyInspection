package nz.myinspection.app.feature.report

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import nz.myinspection.app.ui.theme.*

/** The page has one action. The sheet has them all. */
fun waysOut(isSheet: Boolean): List<HandOff> = listOf(HandOff.OPEN)

/** What leaves this app, and directly after it the action that takes it out. The action is off until the user agreed. It gets the focus when [isFocused] becomes true. */
@Composable
fun ReportActions(state: HandOffState, isFocused: Boolean, onFocus: (Boolean) -> Unit, onOpen: () -> Unit) {
    Surface(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, tonalElevation = 2.dp) { Column(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp)) {
        Text(if (state.isAgreed) "✓ Copy boundary acknowledged" else "↗ Copy boundary", style = MaterialTheme.typography.titleMedium)
        Text("A copy will leave MyInspection and may be stored by another app. The other app gets permission to read this copy for a limited time. It can keep its own copy after that.")
        if (!state.isAgreed) {
            Text("Select I understand to turn on Open PDF.")
            TextButton({ state.isAgreed = true; onFocus(true) }, Modifier.heightIn(min = 48.dp)) { Text("I understand") }
        }
    } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(isFocused) { if (isFocused) focus.requestFocus() }
    val button = Modifier.focusRequester(focus).focusProperties { canFocus = true } // also after a touch, when Android gives a button no focus
    FieldLedgerPrimaryButton({ onFocus(false); onOpen() }, button, state.isAgreed && !state.isBusy) { Text(HandOff.OPEN.label) }
    if (state.isBusy) {
        val inView = remember { BringIntoViewRequester() } // on a phone the text begins below the visible part of the page
        LaunchedEffect(Unit) { inView.bringIntoView() }
        Text("Preparing a copy of the report…", Modifier.bringIntoViewRequester(inView).semantics { liveRegion = LiveRegionMode.Polite })
    }
}
