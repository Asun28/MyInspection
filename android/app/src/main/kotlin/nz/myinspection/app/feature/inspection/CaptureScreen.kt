package nz.myinspection.app.feature.inspection

import android.Manifest.permission.CAMERA
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.EvidenceGap
import nz.myinspection.core.phrase.Phrase

private data object Leave : CaptureStep
private data object OpenReview : CaptureStep
private data class OpenCamera(val pick: PhotoPick) : CaptureStep
private data class OpenRoom(val roomId: String) : CaptureStep
private data class ChooseStatus(val roomId: String, val stableId: String) : CaptureStep

/** The page `INSPECTION_CAPTURE` of the draft that [read] gives. [read], [save] and [savePhoto] run off the main thread. The page retains them, so they hold no activity. Leaving keeps the draft. */
@Composable
fun CaptureScreen(read: suspend () -> CaptureDraft?, save: suspend (RoomSave) -> Boolean, savePhoto: suspend (PhotoPick) -> PhotoProblem?, phrases: (String, String) -> List<Phrase>, keptPlace: suspend () -> CapturePlace?, onPlace: (CapturePlace) -> Unit, onReview: () -> Unit, onCamera: (PhotoPick) -> Unit, onClose: () -> Unit) {
    val page = retain { CapturePage(CoroutineScope(Dispatchers.Main), read, save, savePhoto = savePhoto) }
    var chosenRoom by rememberSaveable { mutableStateOf<String?>(null) }
    var choosing by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) } // the room and the item with the open sheet
    var used by rememberSaveable { mutableStateOf<Triple<String, String, Int>?>(null) } // the room, the item, and which of its two choices takes the focus back
    var last by remember { mutableStateOf<Pair<String, String>?>(null) } // the room and the item that the user touched last
    var lists by remember { mutableStateOf(emptyList<LazyListState>()) } // one for each room; empty until the page knows the kept place, and it then shows the rooms
    var named by remember { mutableStateOf<Pair<String, String>?>(null) } // the room and the item whose name takes the focus once, after the page has opened at a kept place
    var atCamera by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) } // the room and the item that the camera was opened for, until the page shows again
    val name = remember { FocusRequester() }
    val names = remember { mutableMapOf<Pair<String, String>, LayoutCoordinates>() } // where the name of each room and item is
    LaunchedEffect(page) {
        val kept = keptPlace()
        val draft = snapshotFlow { page.draft?.takeIf { it.rooms.isNotEmpty() && page.step == null } }.filterNotNull().first() // after a failed first read the page waits for a later one, and a step asked for during the read comes first
        val start = kept?.within(draft)
        fun isFree() = choosing == null && used == null // the item of an open sheet or of a used choice comes first
        if (start != null) {
            chosenRoom = chosenRoom ?: start.roomId
            last = start.last?.let { start.roomId to it }
            if (start.openNote != null && page.note == null) page.ask(OpenNote(start.roomId, start.openNote))
        }
        lists = draft.rooms.map { if (it.progress.roomInstanceId == start?.roomId && isFree()) LazyListState(it.entry(start.top), start.offset) else LazyListState() }
        launch { snapshotFlow { page.note?.let { it.place to it.text } }.drop(1).filterNotNull().collect { last = it.first } } // a note that opens, and each change of its text
        atCamera?.let { named = it; atCamera = null; return@LaunchedEffect } // also when its name was not on the screen
        if (start == null || start.roomId != chosenRoom || !isFree()) return@LaunchedEffect // no late focus when the user comes back to this room, and none after a used choice took it
        val list = lists[draft.roomIndex(start.roomId)]
        val items = snapshotFlow { list.layoutInfo.visibleItemsInfo.filter { it.key is String } }.first { it.isNotEmpty() }
        val inFull = items.filter { names[start.roomId to it.key]?.run { isAttached && boundsInWindow().height >= size.height } == true } // the bounds are without what the list cuts off
        if (isFree() && page.failed == null) named = start.focus(items.map { "${it.key}" }, inFull.map { "${it.key}" })?.let { start.roomId to it }
    }
    LaunchedEffect(named, page.failedPhoto) { // also after the answer to a failed photo
        val (room, item) = named?.takeIf { page.failedPhoto == null } ?: return@LaunchedEffect
        val index = page.draft?.rooms.orEmpty().indexOfFirst { it.progress.roomInstanceId == room }
        val entry = page.draft?.rooms?.getOrNull(index)?.entry(item) ?: 0
        val list = lists.getOrNull(index)?.takeIf { entry > 0 } ?: return@LaunchedEffect
        chosenRoom = room
        repeat(5) { // the room and the item each need a frame to come on the screen. A scroll of the user cancels scrollToItem and so ends this effect
            if (list.layoutInfo.visibleItemsInfo.none { it.key == item }) list.scrollToItem(entry)
            else if (name.requestFocus(FocusDirection.Enter)) return@LaunchedEffect
            withFrameNanos {}
        }
    }
    val failure = remember { FocusRequester() }
    var photoOf by rememberSaveable { mutableStateOf<Triple<String, String, Boolean>?>(null) } // the room and the item of the last picker, and whether its photo is one of the room. Android can end the process while the picker is open
    var isNews by remember { mutableStateOf(true) } // the message of a failed photo still has to take the focus. Without it each stored note would take the user out of the field
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { source ->
        val (room, item, isOfRoom) = photoOf ?: return@rememberLauncherForActivityResult
        if (source == null) return@rememberLauncherForActivityResult
        isNews = true
        page.addPhoto(PhotoPick(room, item.takeIf { !isOfRoom }, "$source"))
        if (lists.isNotEmpty() && page.failed == null) named = room to item // the button goes with the gap, so the name of the item takes the focus
    }
    fun pickPhoto() = picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    fun ask(next: CaptureStep) { page.ask(next); if (page.failed != null || page.failedPhoto != null) failure.requestFocus() }
    var isCameraOff by rememberSaveable { mutableStateOf(false) } // the page says that the permission is missing
    var refusals by remember { mutableIntStateOf(0) } // each one gives the message the focus, also when it already shows
    val activity = LocalActivity.current; fun isAllowed() = activity?.checkSelfPermission(CAMERA) == PackageManager.PERMISSION_GRANTED
    fun openCamera() { isCameraOff = !isAllowed(); photoOf?.let { (room, item, isOfRoom) -> if (!isCameraOff) ask(OpenCamera(PhotoPick(room, item.takeIf { !isOfRoom }, source = ""))) } }
    val permission = rememberLauncherForActivityResult(RequestPermission()) { openCamera(); refusals++ }; val settings = rememberLauncherForActivityResult(StartActivityForResult()) { isCameraOff = !isAllowed() }
    fun takePhoto() = when (cameraTap(isAllowed(), activity?.shouldShowRequestPermissionRationale(CAMERA) == true, isCameraOff)) { CameraTap.OPEN -> openCamera(); CameraTap.EXPLAIN -> isCameraOff = true; CameraTap.ASK -> permission.launch(CAMERA) }
    fun rate(roomId: String, stableId: String, status: String, choice: Int) {
        if (page.failed != null || page.failedPhoto != null) failure.requestFocus()
        if (!page.canLeave) return
        last = roomId to stableId
        used = Triple(roomId, stableId, choice) // also when the page only reads the draft again, because core can hold another note
        if (!page.rate(roomId, stableId, status)) return
        chosenRoom = roomId // it stays when its last gap goes
        if (choice == 1) page.ask(OpenNote(roomId, stableId))
    }
    if (page.step != null) SideEffect { // a LaunchedEffect with the step as its key would miss the same step asked again before the next frame
        when (val step = page.step) {
            Leave -> onClose()
            OpenReview -> { used = null; onReview() } // Back shows the place that the user left, not a choice from before
            is OpenCamera -> { used = null; atCamera = photoOf?.let { it.first to it.second }; onCamera(step.pick) }
            is OpenRoom -> { chosenRoom = step.roomId; used = null }
            is ChooseStatus -> { choosing = step.roomId to step.stableId; last = choosing }
        }
        page.stepDone()
    }
    LaunchedEffect(page.isBusy, page.failed) { if (!page.isBusy && page.failed != null && (page.isStepAsked || !page.isNoteFailed)) failure.requestFocus() } // without a step the user types on in the field
    LaunchedEffect(page.isBusy, page.failed, page.failedPhoto) {
        if (page.failed != null) isNews = true // its message hides the one of the photo
        else if (isNews && !page.isBusy && page.failedPhoto != null) { isNews = false; named = photoOf?.let { it.first to it.second }; failure.requestFocus() }
    }
    val window = LocalWindowInfo.current
    LaunchedEffect(window) { snapshotFlow { window.isWindowFocused }.collect { if (!it) page.ask(KeepNote) } } // another app, the lock screen or a sheet comes in front, also when no further frame is drawn
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(page.isSaving) {
        isSlow = false
        if (page.isSaving) { delay(300); isSlow = true }
    }
    val undo = remember { SnackbarHostState() }
    LaunchedEffect(page.note?.undo) { // the page ends the time, so a new activity does not start it again
        if (page.note?.undo != null && undo.showSnackbar("Phrase added", "Undo", duration = SnackbarDuration.Indefinite) == SnackbarResult.ActionPerformed) page.undoPhrase()
    }
    BackHandler { ask(Leave) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        TextButton({ ask(Leave) }, Modifier.heightIn(min = 48.dp)) { Text("Save and exit") }
        val shown = page.draft?.takeIf { lists.isNotEmpty() && it.rooms.isNotEmpty() }
        page.failed?.let { Column(Modifier.verticalScroll(rememberScrollState())) { // above the rooms, so its buttons stay within reach on a low screen
            Text(page.lastDraft?.failure(it, page.isNoteFailed).orEmpty(), Modifier.focusRequester(failure).focusable().semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
            FieldLedgerPrimaryButton(page::retry, enabled = !page.isBusy) { Text("Try again") }
            if (page.isNoteFailed && shown != null) FieldLedgerSecondaryButton(page::keepEditing, Modifier.padding(top = 8.dp), !page.isBusy) { Text("Keep editing") }
            FieldLedgerSecondaryButton(page::keepRecorded, Modifier.padding(vertical = 8.dp), !page.isBusy) { Text(if (page.isNoteFailed) "Keep recorded note" else "Keep recorded status") }
        } }
        page.failedPhoto?.takeIf { page.failed == null }?.let { (pick, problem) -> Column(Modifier.verticalScroll(rememberScrollState())) { // after the answer to a failed save
            Text(page.lastDraft.failure(pick, problem), Modifier.focusRequester(failure).focusable().semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
            FieldLedgerPrimaryButton({ isNews = true; page.retryPhoto() }, enabled = !page.isBusy) { Text("Try again") }
            FieldLedgerSecondaryButton(::pickPhoto, Modifier.padding(top = 8.dp), !page.isBusy) { Text("Choose another photo") }
            FieldLedgerSecondaryButton(page::dropPhoto, Modifier.padding(vertical = 8.dp), !page.isBusy) { Text("Go on without this photo") }
        } }
        if (isCameraOff && page.failed == null && page.failedPhoto == null) Column(Modifier.verticalScroll(rememberScrollState())) { // one message at a time
            Text("Camera permission is off. Allow it in Settings or import a photo.", Modifier.focusRequester(failure).focusable().semantics { liveRegion = LiveRegionMode.Polite })
            FieldLedgerSecondaryButton({ settings.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity?.packageName, null))) }, Modifier.padding(vertical = 8.dp)) { Text("Open settings") }
            LaunchedEffect(refusals) { failure.requestFocus() }
        }
        val back = used?.takeIf { page.canLeave } // a choice takes no focus during a save, and the message keeps it during a failed one
        if (shown != null || isSlow) Text(if (isSlow) "Saving…" else if (page.isStored) "Saved on this device" else "", style = MaterialTheme.typography.bodySmall)
        if (shown != null) CaptureRooms(shown, shown.roomIndex(chosenRoom), lists, choosing ?: back?.let { it.first to it.second }, { room, list -> room.place(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset, last, page.note) }, onPlace,
            { room, id -> (if (named == room to id) Modifier.focusRequester(name).focusable() else Modifier).onGloballyPositioned { names[room to id] = it } }, { ask(OpenRoom(it)) }, { ask(OpenReview) }) { room, item ->
            val choice = back?.takeIf { it.first == room && it.second == item.stableId }?.third
            StatusChoice(shown.type, item, !page.isBusy, choice, { used = null }, { rate(room, item.stableId, okStatus(shown.type), 0) }) { ask(ChooseStatus(room, item.stableId)) }
            val isOfRoom = EvidenceGap.ROOM_PHOTO in item.gaps
            if (isOfRoom || EvidenceGap.PHOTO in item.gaps) {
                fun begin() { chosenRoom = room; last = room to item.stableId; photoOf = Triple(room, item.stableId, isOfRoom); named = null }
                if (activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_CAMERA) == true) FieldLedgerSecondaryButton({ begin(); takePhoto() }, Modifier.padding(top = 8.dp), page.canLeave) { Text(if (isOfRoom) "Take room photo" else "Take photo") }
                FieldLedgerSecondaryButton({ begin(); isCameraOff = false; pickPhoto() }, Modifier.padding(top = 8.dp), page.canLeave) { Text(if (isOfRoom) "Import room photo" else "Import photo") }
            }
            ItemNote(page, phrases, room, item) { chosenRoom = room; ask(OpenNote(room, item.stableId)) }
        }
        else if (!page.isBusy && page.failed == null && page.draft?.rooms.isNullOrEmpty()) { Text("Couldn’t open the inspection on this device."); FieldLedgerPrimaryButton(page::reread) { Text("Try again") } }
        SnackbarHost(undo)
        choosing?.let { (room, id) -> // outside the list, so the sheet also stays when a new activity shows the list from its top
            val item = shown?.rooms?.find { it.progress.roomInstanceId == room }?.items?.find { it.stableId == id }
            if (shown != null && item != null) StatusSheet(shown.type, item, !page.isBusy, { choosing = null; used = Triple(room, id, 1) }) { rate(room, id, it, 1); choosing = null }
        }
    }
}

@Composable
private fun ColumnScope.CaptureRooms(draft: CaptureDraft, index: Int, lists: List<LazyListState>, back: Pair<String, String>?, place: (CaptureRoom, LazyListState) -> CapturePlace, onPlace: (CapturePlace) -> Unit, title: (String, String) -> Modifier, onRoom: (String) -> Unit, onReview: () -> Unit, choice: @Composable (String, CaptureItem) -> Unit) {
    val strip = rememberLazyListState(index)
    val room = draft.rooms[index]
    val ids = listOf(room.progress.roomInstanceId) + room.items.map { it.stableId }
    LaunchedEffect(ids) { snapshotFlow { place(room, lists[index]) }.collectLatest { delay(100); onPlace(it) } } // not for each frame of a scroll
    DisposableEffect(ids) { onDispose { onPlace(place(room, lists[index])) } } // also the last 100 ms
    fun open(room: Int) = onRoom(draft.rooms[room].progress.roomInstanceId)
    LaunchedEffect(index) {
        strip.scrollToItem(index) // and then to the middle of the strip
        with(strip.layoutInfo) { visibleItemsInfo.find { it.index == index }?.let { strip.scrollBy(it.offset + (it.size - viewportEndOffset) / 2f) } }
    }
    LaunchedEffect(index, back) { // the list starts at its top in a new activity with an open sheet or a waiting choice
        val entry = draft.rooms[index].entry(back?.takeIf { it.first == draft.rooms[index].progress.roomInstanceId }?.second)
        if (entry > 0 && !lists[index].canScrollBackward && lists[index].layoutInfo.visibleItemsInfo.none { it.index == entry }) lists[index].scrollToItem(entry)
    }
    draft.missing?.let { Text(it) }
    LazyRow(Modifier.selectableGroup(), strip, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(draft.rooms, { _, room -> room.progress.roomInstanceId }) { i, room ->
            FilterChip(i == index, { open(i) }, { Text("${room.name} ${room.progress.completedItems}/${room.progress.totalItems}") }, Modifier.heightIn(min = 48.dp).semantics { role = Role.Tab })
        }
    }
    key(index) {
        LazyColumn(Modifier.weight(1f), lists[index], verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(draft.rooms[index].name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }
            items(draft.rooms[index].items, { it.stableId }) { item -> Box {
                if (item == draft.rooms[index].items.last()) Spacer(Modifier.fillParentMaxHeight()) // under the card, so the list can also show the last item as the first one
                Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.text, title(room.progress.roomInstanceId, item.stableId).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        Text(item.summary(draft.type), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        choice(draft.rooms[index].progress.roomInstanceId, item)
                    }
                }
            } }
        }
    }
    Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
        if (index > 0) FieldLedgerSecondaryButton({ open(index - 1) }, Modifier.weight(1f)) { Text("Previous room") }
        if (index < draft.rooms.lastIndex) FieldLedgerPrimaryButton({ open(index + 1) }, Modifier.weight(1f)) { Text("Next room") }
        else FieldLedgerPrimaryButton(onReview, Modifier.weight(1f)) { Text(draft.reviewLabel) }
    }
}

/** The note of [item]: the field while it is open, else the stored text with the way to open it. An item without a status has none. */
@Composable
private fun ItemNote(page: CapturePage, phrases: (String, String) -> List<Phrase>, room: String, item: CaptureItem, onOpen: () -> Unit) {
    val open = page.note?.takeIf { it.place == room to item.stableId }
    fun type(text: String) { if (page.note?.place == open?.place) page.type(text) } // a late key press does not reach the note of another item
    val field = remember { FocusRequester() }
    if (open != null) {
        NoteField(open.text, field, ::type)
        PhraseChoice(remember(item.status) { item.status?.let { phrases(item.stableId, it) }.orEmpty() }, { field.requestFocus() }) { page.insert(open, it) }
    }
    else if (item.status != null) {
        item.note?.let { Text(it) }
        TextButton(onOpen, Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) { Text(if (item.note == null) "Add note" else "Edit note") }
    }
}

/** The text field of the open note. A phrase and its undo put the cursor at the end, so the user types on behind them. */
@Composable
private fun NoteField(text: String, field: FocusRequester, onText: (String) -> Unit) {
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    if (value.text != text) value = TextFieldValue(text, TextRange(text.length))
    fun change(new: TextFieldValue) {
        val old = value
        value = new
        if (new.text != old.text) onText(new.text) // against the field and not the page, because two changes can come before the next frame
    }
    OutlinedTextField(value, ::change, Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(field), label = { Text("Note") })
}

/** The button `Suggested phrases` with its sheet: the phrases that fit the status, under one heading for each category. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PhraseChoice(phrases: List<Phrase>, onClose: () -> Unit, onPhrase: (String) -> Unit) {
    var isOpen by remember { mutableStateOf(false) } // not saved: the list would open the sheet by itself when the item comes back on the screen
    var chosen by remember(phrases) { mutableStateOf<String?>(null) } // other phrases can have other categories, and a saved filter would come back with them
    val title = remember { FocusRequester() }
    val groups = phrases.groupBy { it.category }
    fun close() { isOpen = false; onClose() }
    if (phrases.isNotEmpty()) TextButton({ isOpen = true }, Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) { Text("Suggested phrases") }
    if (isOpen) ModalBottomSheet(::close, Modifier.semantics { paneTitle = "Suggested phrases" }) {
        LaunchedEffect(Unit) { title.requestFocus() }
        Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            TextButton(::close, Modifier.heightIn(min = 48.dp)) { Text("Close") }
            Text("Suggested phrases", Modifier.focusRequester(title).focusable().semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        }
        FlowRow(Modifier.padding(16.dp, 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
            for (category in groups.keys) FilterChip(category == chosen, { chosen = category.takeIf { it != chosen } }, { Text(phraseGroup(category)) }, Modifier.heightIn(min = 48.dp))
        }
        LazyColumn(Modifier.weight(1f, fill = false).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((category, group) in groups) if (chosen == null || category == chosen) {
                item { Text(phraseGroup(category), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall) }
                items(group) { TextButton({ onPhrase(it.en); close() }, Modifier.heightIn(min = 48.dp)) { Text(it.en) } }
            }
        }
    }
}

/** `OK` and `Needs attention` with the same width, one below the other where the labels do not fit beside each other. A disabled choice loses the focus, so the choice [back] takes it again. */
@Composable
private fun StatusChoice(type: String, item: CaptureItem, isEnabled: Boolean, back: Int?, onBack: () -> Unit, onOk: () -> Unit, onAttention: () -> Unit) = BoxWithConstraints(Modifier.selectableGroup()) {
    val focus = remember { List(2) { FocusRequester() } }
    LaunchedEffect(back) { if (back != null) { focus[back].requestFocus(); onBack() } }
    val choices = @Composable { width: Modifier ->
        FieldLedgerRadioRow(item.status == okStatus(type), onOk, width.focusRequester(focus[0]), isEnabled) { Text("OK") }
        FieldLedgerRadioRow(item.status in item.adverse(type), onAttention, width.focusRequester(focus[1]), isEnabled) { Text("Needs attention") }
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
