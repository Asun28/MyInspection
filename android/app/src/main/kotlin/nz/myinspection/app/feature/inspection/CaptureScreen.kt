package nz.myinspection.app.feature.inspection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.application.CaptureDraft

/** The page `INSPECTION_CAPTURE` of the draft that [read] gives. [read] runs off the main thread. Leaving keeps the draft. */
@Composable
fun CaptureScreen(read: suspend () -> CaptureDraft?, onClose: () -> Unit) {
    var draft by remember { mutableStateOf<CaptureDraft?>(null) }
    var isRead by remember { mutableStateOf(false) }
    var chosenRoom by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(isRead) { if (!isRead) { draft = read(); isRead = true } }
    Column(Modifier.padding(horizontal = 16.dp)) {
        TextButton(onClose, Modifier.heightIn(min = 48.dp)) { Text("Save and exit") }
        val shown = draft?.takeIf { it.rooms.isNotEmpty() }
        if (shown != null) CaptureRooms(shown, shown.roomIndex(chosenRoom)) { chosenRoom = it }
        else if (isRead) { Text("Couldn’t open the inspection on this device."); FieldLedgerPrimaryButton({ isRead = false }) { Text("Try again") } }
    }
}

@Composable
private fun ColumnScope.CaptureRooms(draft: CaptureDraft, index: Int, onRoom: (String) -> Unit) {
    val strip = rememberLazyListState(index)
    val lists = remember { draft.rooms.map { LazyListState() } }
    fun open(room: Int) = onRoom(draft.rooms[room].progress.roomInstanceId)
    LaunchedEffect(index) { strip.scrollToItem(index) }
    draft.missing?.let { Text(it) }
    LazyRow(Modifier.selectableGroup(), strip, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(draft.rooms, { _, room -> room.progress.roomInstanceId }) { i, room ->
            FilterChip(i == index, { open(i) }, { Text("${room.name} ${room.progress.completedItems}/${room.progress.totalItems}") }, Modifier.heightIn(min = 48.dp).semantics { role = Role.Tab })
        }
    }
    key(index) {
        LazyColumn(Modifier.weight(1f), lists[index], verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(draft.rooms[index].name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }
            items(draft.rooms[index].items, { it.stableId }) { item ->
                Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        Text(item.summary(draft.type))
                    }
                }
            }
        }
    }
    Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
        if (index > 0) FieldLedgerSecondaryButton({ open(index - 1) }, Modifier.weight(1f)) { Text("Previous room") }
        if (index < draft.rooms.lastIndex) FieldLedgerPrimaryButton({ open(index + 1) }, Modifier.weight(1f)) { Text("Next room") }
    }
}
