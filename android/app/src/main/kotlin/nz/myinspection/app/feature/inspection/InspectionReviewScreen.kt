package nz.myinspection.app.feature.inspection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import nz.myinspection.app.ui.theme.*
import nz.myinspection.core.application.CaptureDraft

/** The page `INSPECTION_REVIEW` of the draft that [read] gives: each item with missing evidence under its room. [onFix] goes back to the item of a row.
 * Without missing evidence it asks and then runs [finishDraft]. The page retains it, so it holds no activity. [onFinished] leaves the finished inspection. */
@Composable
fun InspectionReviewScreen(read: suspend () -> CaptureDraft?, addressOf: suspend (String) -> String?, finishDraft: suspend () -> FinishResult, onFix: (ReviewRow) -> Unit, onFinished: () -> Unit) = Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    var tries by remember { mutableIntStateOf(0) }
    var isRead by remember { mutableStateOf(false) } // it stays, so a second read that fails leaves the message and the focus where they are
    var draft by remember { mutableStateOf<CaptureDraft?>(null) }
    var address by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tries) { val next = read(); address = next?.let { addressOf(it.propertyId) }; draft = next; isRead = true }
    val finish = retain { InspectionFinish(CoroutineScope(Dispatchers.Main), finishDraft) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val action = remember { FocusRequester() } // its button can have the focus also after a touch, when Android gives a button none
    BackHandler(finish.isRunning || finish.result == FinishResult.FINISHED) { if (!finish.isRunning) onFinished() } // core can have finished it, so the page waits for the answer
    LaunchedEffect(finish.ended) { if (finish.result == FinishResult.INCOMPLETE) tries++ }
    val review = draft?.review
    if (finish.isRunning) Announced("Finishing inspection…") else key(finish.ended) { finish.result?.problem?.let { Announced(it, MaterialTheme.colorScheme.error, LocalTextStyle.current) } }
    if (finish.result == FinishResult.FINISHED) {
        Announced("Inspection finished")
        Text("Its ratings, notes and photos are read-only on this device.")
        FieldLedgerPrimaryButton(onFinished) { Text("Open property") }
    }
    else if (review != null) {
        Text(review.completion, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (review.missing == 0) draft?.readiness?.forEach { Text(it) }
        LazyColumn(Modifier.weight(1f)) {
            for (room in review.rooms) {
                item { Text(room.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium) }
                items(room.rows) { row -> ListItem({ Text(row.text) }, Modifier.clickable(role = Role.Button) { onFix(row) }, supportingContent = { Text(row.missing) }, trailingContent = { Text("Fix") }) }
            }
        }
        val first = review.rooms.firstOrNull()?.rows?.first()
        FieldLedgerPrimaryButton({ if (first != null) onFix(first) else isAsking = true }, Modifier.padding(bottom = 8.dp).focusRequester(action).focusProperties { canFocus = true }, !finish.isRunning) { Text(review.action) }
        if (isAsking && first == null) FieldLedgerAlertDialog("Make this inspection read-only?", draft?.permanence(address).orEmpty(), review.action, { isAsking = false; finish.run(review.missing) }) { isAsking = false; action.requestFocus() }
    }
    else if (isRead && !finish.isRunning) { // after a finish without a clear result the draft can be gone, and only a second finish tells
        if (finish.result != FinishResult.FAILED) Text("Couldn’t open the inspection on this device.")
        FieldLedgerPrimaryButton({ if (finish.result == FinishResult.FAILED) finish.run(0) else tries++ }) { Text("Try again") }
    }
}

/** A text that takes the focus when it comes. */
@Composable
private fun Announced(text: String, color: Color = Color.Unspecified, style: TextStyle = MaterialTheme.typography.titleLarge) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(text) { focus.requestFocus() }
    Text(text, Modifier.focusRequester(focus).focusable().semantics { heading() }, color, style = style)
}
