package nz.myinspection.app.feature.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton

/**
 * The content of `SCHEDULE_ROOT`. [read] runs each time the page opens, and once for each `Try again`, which stays off
 * until that read ends. No control asks for a reminder yet, so no banner of [ScheduleScreen] shows and its two callbacks do nothing.
 */
@Composable
fun SchedulePage(read: suspend () -> ScheduleRead, onOpenProperty: (String) -> Unit, onAddProperty: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<IndexedValue<ScheduleRead>?>(null, attempt) { value = IndexedValue(attempt, read()) }
    when (val shown = result?.value) {
        null -> Unit
        ScheduleRead.Failed -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Couldn’t read the schedule on this device.")
            FieldLedgerPrimaryButton({ attempt++ }, enabled = result?.index == attempt) { Text("Try again") }
        }
        is ScheduleRead.Loaded -> ScheduleScreen(
            state = ScheduleReducer.reduce(ScheduleReducer.initial(), ScheduleEvent.OccurrencesLoaded(shown.occurrences)).state,
            now = Instant.now(),
            zone = ZoneId.of("Pacific/Auckland"),
            onEvent = { if (it is ScheduleEvent.RowActivated) onOpenProperty(it.propertyId) },
            onRetry = {},
            onOpenSettings = {},
            onNext = onAddProperty,
        )
    }
}
