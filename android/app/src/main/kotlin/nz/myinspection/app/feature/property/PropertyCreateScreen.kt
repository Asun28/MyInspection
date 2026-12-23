package nz.myinspection.app.feature.property

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import nz.myinspection.app.ui.theme.FieldLedgerAlertDialog
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.app.ui.theme.FieldLedgerRadioGroup
import nz.myinspection.core.application.PropertyKind

/** The page `PROPERTY_CREATE`. [store] saves a complete form off the main thread; the page retains it, so it holds no activity. */
@Composable
fun PropertyCreateScreen(store: suspend (PropertyForm) -> Boolean, onClose: () -> Unit) {
    var form by rememberSaveable { mutableStateOf(PropertyForm()) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val save = retain { PropertySave(CoroutineScope(Dispatchers.Main), store) }
    val fields = remember { List(3) { FocusRequester() } }
    val failure = remember { FocusRequester() }
    val trigger = remember { FocusRequester() }
    fun edit(next: PropertyForm) { form = save.edit(form, next) }
    fun leave() = when (save.exitOf(form)) {
        PropertyExit.STAY -> Unit
        PropertyExit.ASK -> isAsking = true
        PropertyExit.CLOSE -> onClose()
    }
    LaunchedEffect(save.state) { if (save.state == PropertySave.State.SAVED) onClose() }
    LaunchedEffect(save.failures) { if (save.state == PropertySave.State.FAILED) failure.requestFocus() }
    BackHandler { leave() }
    Column(Modifier.padding(horizontal = 16.dp)) {
        TextButton({ leave() }, Modifier.heightIn(min = 48.dp).focusRequester(trigger)) { Text("Cancel") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(form.address, { edit(form.copy(address = it)) }, Modifier.fillMaxWidth().focusRequester(fields[0]),
                label = { Text("Address") }, supportingText = form.addressError?.let { { Text(it) } }, isError = form.addressError != null, singleLine = true)
            FieldLedgerRadioGroup("Occupancy", form.kindError, fields[1], listOf("Rental" to PropertyKind.RENTAL, "Owner-occupied" to PropertyKind.OWNER_OCCUPIED),
                form.kind) { edit(form.copy(kind = it)) }
            FieldLedgerRadioGroup("Boarding house status", form.boardingHouseError, fields[2], listOf("Boarding house" to true, "Not a boarding house" to false),
                form.isBoardingHouse) { edit(form.copy(isBoardingHouse = it)) }
        }
        if (save.state == PropertySave.State.FAILED) Text("Couldn’t save the property. Try again or keep editing.",
            Modifier.focusRequester(failure).focusable(), color = MaterialTheme.colorScheme.error)
        FieldLedgerPrimaryButton({
            form = form.copy(areErrorsShown = true)
            form.firstMissing?.let { fields[it].requestFocus() } ?: save.start(form)
        }, Modifier.padding(vertical = 8.dp)) { Text("Save property") }
    }
    if (isAsking && !save.isLocked) FieldLedgerAlertDialog("Discard your answers?", "This property is not saved. Its answers on this page will be lost.",
        "Discard answers", onConfirm = onClose, onCancel = { isAsking = false; trigger.requestFocus() })
}
