package nz.myinspection.app.feature.property

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nz.myinspection.app.feature.report.*
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton

/** The row that takes the focus after the sheet of [closed]: its own, else the next one of [before] that is still there [now], else the nearest one before it. Null means the heading of the list. */
fun focusedRow(closed: String, before: List<String>, now: List<String>): String? = (before.dropWhile { it != closed } + before.takeWhile { it != closed }.reversed()).find { it in now }

/** The page `PROPERTY_HUB` of the one property that [read] gives. Only [readHub] reads its finished inspections, so take no other read. A row of them opens [sheet] for the id of the inspection. */
@Composable
fun PropertyHubScreen(read: suspend () -> PropertiesState, onStart: () -> Unit, onContinue: (String) -> Unit, sheet: @Composable (String, () -> Unit) -> Unit) = PropertyRead(read) { found ->
    val rows = found.past.map { it.inspectionId }
    var open by rememberSaveable { mutableStateOf<Pair<String, List<String>>?>(null) } // with the rows of that time, because a new process reads them again
    var closed by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    val focused = closed?.let { (id, before) -> focusedRow(id, before, rows) }
    val list = remember { FocusRequester() }
    val property = found.properties.single()
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(property.address, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Text(property.kindLabel)
        Text(if (property.boardingHouse) "Boarding house" else "Not a boarding house")
        val draft = found.drafts[property.id]
        if (draft != null) FieldLedgerPrimaryButton({ onContinue(draft) }) { Text("Continue inspection") } else FieldLedgerPrimaryButton(onStart) { Text("Start inspection") }
        Text("Past inspections", Modifier.focusRequester(list).focusable().semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        if (found.past.isEmpty()) Text("No finalized inspections yet")
        for (past in found.past) {
            val focus = remember { FocusRequester() }
            ListItem({ Text(past.title) }, Modifier.focusRequester(focus).focusProperties { canFocus = true }.clickable(onClickLabel = "Report actions", role = Role.Button) { closed = null; open = past.inspectionId to rows },
                supportingContent = { Text(shownTime(past.scheduledAt)) }, tonalElevation = 2.dp)
            if (past.inspectionId == focused) LaunchedEffect(Unit) { focus.requestFocus() }
        }
        if (closed != null && focused == null) LaunchedEffect(Unit) { list.requestFocus() }
        open?.let { shown -> sheet(shown.first) { closed = shown; open = null } }
    }
}
