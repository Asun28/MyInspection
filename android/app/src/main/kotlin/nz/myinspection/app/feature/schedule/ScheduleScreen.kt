package nz.myinspection.app.feature.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId

/**
 * The Compose wiring for the schedule route. This card proves only that the typed presentation
 * contract compiles against a real Compose tree: no runtime, pixel or semantics-tree behaviour is
 * claimed, and every behavioural assertion lives in ScheduleUiTest against SchedulePresentation,
 * the reducer and the presenter instead.
 *
 * Nothing here decides what a state says or which action it offers. Both are read from
 * SchedulePresentation, and that is where the tested copy lives. A state added to the sealed type
 * later fails to compile there rather than quietly rendering blank, because contentOf reduces over
 * that type exhaustively.
 *
 * The content screen is drawn row by row rather than from the flat list contentOf returns, because
 * each row owns a click target. A test asserts that the reconstruction, countPhrase plus
 * rowContentOf per row, equals contentOf element for element. Be precise about what that buys: it
 * pins the two model-level paths to each other, and it says nothing whatever about this file. No
 * test here executes ScheduleScreen, so dropping the count or the rows from the branch below would
 * not fail anything. A4 puts the Compose runtime outside the test surface, so that this composable
 * draws what the projection returns is manual design review, not an automated claim.
 *
 * Chrome still carries visible text here. T4-SCHEDULE-UI-SYMBOL-CHROME replaces these labels with
 * glyphs, turns the same ScheduleActionName into an accessible name, and binds the dp values of this
 * file to its typed tokens. The gutter, the list row and the gap between two rows follow
 * context/DESIGN.md. The other distances are those of the Notice and retention screens.
 */
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    now: Instant,
    zone: ZoneId,
    onEvent: (ScheduleEvent) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        listOfNotNull(SchedulePresentation.failureBannerOf(state), SchedulePresentation.feedbackBannerOf(state))
            .forEach { banner -> FeedbackBanner(banner, onEvent, onRetry, onNext, onOpenSettings) }
        when (val screen = state.screen) {
            is ScheduleScreenState.Content -> {
                ContentText(SchedulePresentation.countPhrase(screen.rows.size), screenGutter)
                ScheduleRows(rows = screen.rows, now = now, zone = zone, onEvent = onEvent)
            }

            else -> SchedulePresentation.contentOf(screen, now, zone).forEach { value ->
                ContentText(value, screenGutter)
            }
        }
        when (val action = SchedulePresentation.actionOf(state.screen)) {
            is ScheduleStateAction.One ->
                ActionButton(action, onEvent, onRetry, onNext, onOpenSettings)

            is ScheduleStateAction.None -> Unit
        }
    }
}

/** The screen gutter. A row has none of its own, because ListItem insets its content by the same 16dp. */
private val screenGutter = Modifier.padding(horizontal = 16.dp)

/**
 * One content value. A due line draws both of its fields: the absolute date is the value's own
 * text, and the relative phrase follows it rather than replacing it. That the DueLine value carries
 * both is asserted. That this composable draws both is compile-only evidence and manual review,
 * like everything else in this file.
 */
@Composable
private fun ContentText(value: ScheduleContentValue, modifier: Modifier = Modifier) {
    Text(text = value.text, modifier = modifier)
    if (value is ScheduleContentValue.DueLine) {
        Text(text = value.relative, modifier = modifier)
    }
}

/**
 * The feedback banner: its copy and its secondary recovery, if any, drawn as one region so the recovery
 * sits inside the banner rather than loose beside the screen's own primary action (REQ-048).
 */
@Composable
private fun FeedbackBanner(
    banner: ScheduleFeedbackBanner,
    onEvent: (ScheduleEvent) -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = screenGutter.fillMaxWidth()) {
        banner.content.forEach { value -> ContentText(value) }
        if (banner.recovery != null) Button(
            onClick = { perform(banner.recovery.slot, onEvent, onRetry, onNext, onOpenSettings) },
        ) {
            Text(text = banner.recovery.actionName.phrase)
        }
    }
}

/** Routes one action slot to the callback that performs it. Shared so the two call sites agree. */
private fun perform(
    slot: ScheduleActionSlot,
    onEvent: (ScheduleEvent) -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when (slot) {
        ScheduleActionSlot.NEXT -> onNext()
        ScheduleActionSlot.CLEAR_FILTER -> onEvent(ScheduleEvent.FilterSelected(null))
        ScheduleActionSlot.RETRY -> onRetry()
        ScheduleActionSlot.OPEN_SETTINGS -> onOpenSettings()
    }
}

@Composable
private fun ActionButton(
    action: ScheduleStateAction.One,
    onEvent: (ScheduleEvent) -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Button(onClick = { perform(action.slot, onEvent, onRetry, onNext, onOpenSettings) }, modifier = screenGutter) {
        Text(text = action.actionName.phrase)
    }
}

@Composable
private fun ScheduleRows(
    rows: List<ScheduleRow>,
    now: Instant,
    zone: ZoneId,
    onEvent: (ScheduleEvent) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items = rows, key = { row -> row.propertyId + row.inspectionType.name }) { row ->
            val content = SchedulePresentation.rowContentOf(row, now, zone)
            ListItem(
                headlineContent = { ContentText(content.first()) },
                modifier = Modifier.clickable(onClickLabel = "Open property", role = Role.Button) {
                    onEvent(ScheduleEvent.RowActivated(row.propertyId, row.inspectionType))
                },
                supportingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        content.drop(1).forEach { value -> ContentText(value) }
                    }
                },
            )
        }
    }
}
