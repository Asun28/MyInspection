package nz.myinspection.app.feature.property

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton

/** The row that takes the focus after the sheet of [closed]. */
fun focusedRow(closed: String, before: List<String>, now: List<String>): String? = closed.takeIf { it in before && it in now }

/** The page `PROPERTY_HUB` of the one property that [read] gives. */
@Composable
fun PropertyHubScreen(read: suspend () -> PropertiesState, onStart: () -> Unit, onContinue: (String) -> Unit) = PropertyRead(read) { found ->
    val property = found.properties.single()
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(property.address, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Text(property.kindLabel)
        Text(if (property.boardingHouse) "Boarding house" else "Not a boarding house")
        val draft = found.drafts[property.id]
        if (draft != null) FieldLedgerPrimaryButton({ onContinue(draft) }) { Text("Continue inspection") } else FieldLedgerPrimaryButton(onStart) { Text("Start inspection") }
    }
}
