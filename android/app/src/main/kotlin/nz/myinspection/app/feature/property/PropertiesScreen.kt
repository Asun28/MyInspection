package nz.myinspection.app.feature.property

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.application.PropertySummary

/** The list of `PROPERTIES_ROOT`. [read] runs each time the page opens, and once for each `Try again`. */
@Composable
fun PropertiesScreen(read: suspend () -> PropertiesState) {
    var attempt by remember { mutableIntStateOf(0) }
    val state by produceState<PropertiesState>(PropertiesState.Loading, attempt) { value = read() }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val shown = state) {
            PropertiesState.Loading -> Unit
            PropertiesState.Failed -> {
                Text("Couldn’t read the properties on this device.")
                Button({ attempt++ }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Try again") }
            }
            is PropertiesState.Loaded -> if (shown.properties.isEmpty()) {
                Text("No properties yet", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Text("An inspection needs a property.")
            } else LazyColumn(contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shown.properties, key = { it.id }) { PropertySummaryCard(it) }
            }
        }
    }
}

@Composable
private fun PropertySummaryCard(property: PropertySummary) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp)) {
            Text(property.address, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(if (property.kind == PropertyKind.RENTAL) "Rental" else "Owner-occupied")
        }
    }
}
