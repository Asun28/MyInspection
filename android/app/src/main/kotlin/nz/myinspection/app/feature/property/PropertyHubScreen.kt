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

/** The page `PROPERTY_HUB` of the one property that [read] gives. Screen fix 2 of issue #706 replaces its last line with the inspection action. */
@Composable
fun PropertyHubScreen(read: suspend () -> PropertiesState) = PropertyRead(read) { found ->
    val property = found.properties.single()
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(property.address, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Text(property.kindLabel)
        Text(if (property.boardingHouse) "Boarding house" else "Not a boarding house")
        Text("Inspections are not available in this version.")
    }
}
