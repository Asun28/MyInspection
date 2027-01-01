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
fun waysOut(isSheet: Boolean): List<HandOff> = if (isSheet) HandOff.entries else listOf(HandOff.OPEN)

/** What leaves this app, and directly after it the [ways] out. They are off until the user agreed. The action [focused] gets the focus. */
@Composable
fun ReportActions(state: HandOffState, ways: List<HandOff>, focused: HandOff?, onFocus: (HandOff?) -> Unit, onHandOff: (HandOff) -> Unit) {
    Surface(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, tonalElevation = 2.dp) { Column(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp)) {
        Text(if (state.isAgreed) "✓ Copy boundary acknowledged" else "↗ Copy boundary", style = MaterialTheme.typography.titleMedium)
        Text("A copy will leave MyInspection and may be stored by another app. The other app gets permission to read this copy for a limited time. It can keep its own copy after that.")
        if (!state.isAgreed) {
            Text("Select I understand to turn on ${ways.singleOrNull()?.label ?: "the actions below"}.")
            TextButton({ state.isAgreed = true; onFocus(HandOff.OPEN) }, Modifier.heightIn(min = 48.dp)) { Text("I understand") }
        }
    } }
    for (way in ways) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(focused) { if (focused == way) focus.requestFocus() }
        val button = Modifier.focusRequester(focus).focusProperties { canFocus = true } // also after a touch, when Android gives a button no focus
        val run = { onFocus(null); onHandOff(way) }
        if (way == HandOff.OPEN) FieldLedgerPrimaryButton(run, button, state.isAgreed && !state.isBusy) { Text(way.label) }
        else FieldLedgerSecondaryButton(run, button, state.isAgreed && !state.isBusy) { Text(way.label) }
    }
    if (state.isBusy) {
        val inView = remember { BringIntoViewRequester() } // on a phone the text begins below the visible part of the page
        LaunchedEffect(Unit) { inView.bringIntoView() }
        Text("Preparing a copy of the report…", Modifier.bringIntoViewRequester(inView).semantics { liveRegion = LiveRegionMode.Polite })
    }
}
