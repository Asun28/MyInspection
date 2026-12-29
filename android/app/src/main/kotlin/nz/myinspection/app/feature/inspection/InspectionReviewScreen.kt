package nz.myinspection.app.feature.inspection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.core.application.CaptureDraft

/** The page `INSPECTION_REVIEW` of the draft that [read] gives: each item with missing evidence under its room. [onFix] goes back to the item of a row. */
@Composable
fun InspectionReviewScreen(read: suspend () -> CaptureDraft?, onFix: (ReviewRow) -> Unit) = Column(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
    var tries by remember { mutableIntStateOf(0) }
    var isRead by remember { mutableStateOf(false) } // it stays, so a second read that fails leaves the message and the focus where they are
    var draft by remember { mutableStateOf<CaptureDraft?>(null) }
    LaunchedEffect(tries) { draft = read(); isRead = true }
    val review = draft?.review
    if (review != null) {
        Text(review.completion, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (review.missing == 0) Text("All required evidence captured")
        LazyColumn(Modifier.weight(1f)) {
            for (room in review.rooms) {
                item { Text(room.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium) }
                items(room.rows) { row -> ListItem({ Text(row.text) }, Modifier.clickable(role = Role.Button) { onFix(row) }, supportingContent = { Text(row.missing) }, trailingContent = { Text("Fix") }) }
            }
        }
        review.rooms.firstOrNull()?.let { FieldLedgerPrimaryButton({ onFix(it.rows.first()) }, Modifier.padding(bottom = 8.dp)) { Text(review.action) } }
    }
    else if (isRead) { Text("Couldn’t open the inspection on this device."); FieldLedgerPrimaryButton({ tries++ }) { Text("Try again") } }
}
