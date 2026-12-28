package nz.myinspection.app.feature.inspection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.application.*

private data object Leave : CaptureStep
private data class OpenRoom(val roomId: String) : CaptureStep
private data class ChooseStatus(val roomId: String, val stableId: String) : CaptureStep

/** The page `INSPECTION_CAPTURE` of the draft that [read] gives. [read] and [save] run off the main thread. The page retains them, so they hold no activity. Leaving keeps the draft. */
@Composable
fun CaptureScreen(read: suspend () -> CaptureDraft?, save: suspend (RoomSave) -> Boolean, onClose: () -> Unit) {
    val page = retain { CapturePage(CoroutineScope(Dispatchers.Main), read, save) }
    var chosenRoom by rememberSaveable { mutableStateOf<String?>(null) }
    var choosing by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) } // the room and the item with the open sheet
    val failure = remember { FocusRequester() }
    fun ask(next: CaptureStep) { page.ask(next); if (page.failed != null) failure.requestFocus() }
    fun rate(roomId: String, stableId: String, status: String) {
        if (page.failed != null) failure.requestFocus()
        else if (page.rate(roomId, stableId, status)) chosenRoom = roomId // it stays when its last gap goes
    }
    if (page.step != null) SideEffect { // a LaunchedEffect with the step as its key would miss the same step asked again before the next frame
        when (val step = page.step) {
            Leave -> onClose()
            is OpenRoom -> chosenRoom = step.roomId
            is ChooseStatus -> choosing = step.roomId to step.stableId
        }
        page.stepDone()
    }
    LaunchedEffect(page.isBusy, page.failed) { if (!page.isBusy && page.failed != null) failure.requestFocus() }
    BackHandler { ask(Leave) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        TextButton({ ask(Leave) }, Modifier.heightIn(min = 48.dp)) { Text("Save and exit") }
        val shown = page.draft?.takeIf { it.rooms.isNotEmpty() }
        page.failed?.let { Column(Modifier.verticalScroll(rememberScrollState())) { // above the rooms, so its buttons stay within reach on a low screen
            Text(page.lastDraft?.failure(it, page.isNoteFailed).orEmpty(), Modifier.focusRequester(failure).focusable(), color = MaterialTheme.colorScheme.error)
            FieldLedgerPrimaryButton(page::retry, enabled = !page.isBusy) { Text("Try again") }
            FieldLedgerSecondaryButton(page::keepRecorded, Modifier.padding(vertical = 8.dp), !page.isBusy) { Text("Keep recorded status") }
        } }
        if (shown != null) CaptureRooms(shown, shown.roomIndex(chosenRoom), { ask(OpenRoom(it)) }) { room, item ->
            StatusChoice(shown.type, item, !page.isBusy, { rate(room, item.stableId, okStatus(shown.type)) }) { ask(ChooseStatus(room, item.stableId)) }
        }
        else if (!page.isBusy && page.failed == null) { Text("Couldn’t open the inspection on this device."); FieldLedgerPrimaryButton(page::reread) { Text("Try again") } }
        choosing?.let { (room, id) -> // outside the list, so the sheet also stays when a new activity shows the list from its top
            val item = shown?.rooms?.find { it.progress.roomInstanceId == room }?.items?.find { it.stableId == id }
            if (shown != null && item != null) StatusSheet(shown.type, item, !page.isBusy, { choosing = null }) { rate(room, id, it); choosing = null }
        }
    }
}

@Composable
private fun ColumnScope.CaptureRooms(draft: CaptureDraft, index: Int, onRoom: (String) -> Unit, choice: @Composable (String, CaptureItem) -> Unit) {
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
                        Text(item.summary(draft.type), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        choice(draft.rooms[index].progress.roomInstanceId, item)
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

/** `OK` and `Needs attention` with the same width, one below the other where the labels do not fit beside each other. */
@Composable
private fun StatusChoice(type: String, item: CaptureItem, isEnabled: Boolean, onOk: () -> Unit, onAttention: () -> Unit) = BoxWithConstraints(Modifier.selectableGroup()) {
    val choices = @Composable { width: Modifier ->
        FieldLedgerRadioRow(item.status == okStatus(type), onOk, width, isEnabled) { Text("OK") }
        FieldLedgerRadioRow(item.status in item.adverse(type), onAttention, width, isEnabled) { Text("Needs attention") }
    }
    if (maxWidth < 328.dp * LocalDensity.current.fontScale) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { choices(Modifier) } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { choices(Modifier.weight(1f)) }
}

/** The sheet behind `Needs attention`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusSheet(type: String, item: CaptureItem, isEnabled: Boolean, onDismiss: () -> Unit, onStatus: (String) -> Unit) = ModalBottomSheet(onDismiss, Modifier.semantics { paneTitle = item.text }) {
    val title = remember { FocusRequester() }
    LaunchedEffect(Unit) { title.requestFocus() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).selectableGroup(), Arrangement.spacedBy(8.dp)) {
        Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            TextButton(onDismiss, Modifier.heightIn(min = 48.dp)) { Text("Close") }
            Text(item.text, Modifier.focusRequester(title).focusable().semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        }
        for (status in item.adverse(type)) FieldLedgerRadioRow(status == item.status, { onStatus(status) }, enabled = isEnabled) { Text(statusWord(type, status)) }
    }
}
