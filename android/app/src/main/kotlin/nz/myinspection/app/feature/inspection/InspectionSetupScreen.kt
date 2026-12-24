package nz.myinspection.app.feature.inspection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.*
import kotlinx.coroutines.*
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.capture.ItemPhotoPolicy

/** The page `INSPECTION_SETUP`. [read] and [start] run off the main thread; the page retains [start], so it holds no activity. */
@Composable
fun InspectionSetupScreen(read: suspend () -> InspectionSetup?, start: suspend (InspectionSetup) -> String?, onClose: () -> Unit, onOpen: (String) -> Unit) {
    var setup by rememberSaveable { mutableStateOf<InspectionSetup?>(null) }
    var isRead by rememberSaveable { mutableStateOf(false) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val run = retain { InspectionStart(CoroutineScope(Dispatchers.Main), start) }
    val trigger = remember { FocusRequester() }
    fun leave() { if (!run.isRunning && run.inspectionId == null) { if (setup?.let { it.photoPolicy != it.defaultPolicy } == true) isAsking = true else onClose() } }
    LaunchedEffect(isRead) { if (!isRead) { setup = read(); isRead = true } }
    LaunchedEffect(run.inspectionId) { run.inspectionId?.let(onOpen) }
    BackHandler { leave() }
    Column(Modifier.padding(horizontal = 16.dp)) {
        TextButton({ leave() }, Modifier.heightIn(min = 48.dp).focusRequester(trigger)) { Text("Cancel") }
        if (isRead && setup == null) { Text("Couldn’t prepare the inspection on this device."); FieldLedgerPrimaryButton({ isRead = false }) { Text("Try again") } }
        val shown = setup ?: return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(shown.address, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            val device = LocalConfiguration.current
            val time = DateTimeFormatter.ofLocalizedDateTime(if (device.screenWidthDp < 320) FormatStyle.MEDIUM else FormatStyle.LONG, FormatStyle.SHORT)
                .withLocale(device.locales[0]).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(shown.scheduledAt))
            val facts = listOfNotNull("Routine inspection", "No tenancy is recorded for this property, so this inspection cannot be the baseline of an exit inspection.".takeIf { shown.isRental },
                time, "Routine checklist, version 2")
            facts.forEach { Text(it) }
            FieldLedgerRadioGroup("Photo for", null, remember { FocusRequester() }, listOf("Every item" to ItemPhotoPolicy.EVERY_RATED_ITEM, "Issues only" to ItemPhotoPolicy.ADVERSE_ONLY),
                shown.photoPolicy) { if (!run.isRunning) setup = shown.copy(photoPolicy = it) }
            Text("Ready to inspect", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text((listOf(shown.address) + facts + if (shown.photoPolicy == ItemPhotoPolicy.EVERY_RATED_ITEM) "Photo for: Every item" else "Photo for: Issues only").joinToString("\n"))
        }
        if (run.failures > 0 && !run.isRunning) Text("Couldn’t start the inspection. Try again.", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        FieldLedgerPrimaryButton({ run.run(shown) }, Modifier.padding(vertical = 8.dp)) { Text("Start inspection") }
    }
    if (isAsking) FieldLedgerAlertDialog("Discard your answers?", "The inspection is not started. Your choice on this page will be lost.", "Discard answers",
        onConfirm = onClose, onCancel = { isAsking = false; trigger.requestFocus() })
}
