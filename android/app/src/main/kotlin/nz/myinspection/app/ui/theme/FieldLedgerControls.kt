package nz.myinspection.app.ui.theme

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The size of `button-primary` in context/DESIGN.md: as wide as its parent and at least 56dp high. */
@Composable
fun FieldLedgerPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, content = content)

/** The size of `button-secondary` in context/DESIGN.md: as wide as its parent and at least 56dp high. */
@Composable
fun FieldLedgerSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = FilledTonalButton(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled, content = content)

/** The size and the colours of `button-destructive` in context/DESIGN.md. Enable it only after the user has read what goes and has confirmed it. */
@Composable
fun FieldLedgerDestructiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier.fillMaxWidth().heightIn(min = 56.dp), enabled,
    colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError), content = content)

/** One option of a `radio-group`, at least 56dp high. The whole row takes the tap; the caller sets `selectableGroup`. */
@Composable
fun FieldLedgerRadioRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected, enabled, Role.RadioButton, onClick = onClick),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    RadioButton(selected, onClick = null, enabled = enabled)
    label()
}

/** A `radio-group` with one row for each option. [label] and [error] are one focus stop, so [focus] makes a screen reader read both. */
@Composable
fun <T> FieldLedgerRadioGroup(
    label: String,
    error: String?,
    focus: FocusRequester,
    options: List<Pair<String, T>>,
    selected: T?,
    onSelect: (T) -> Unit,
) = Column {
    Column(Modifier.focusRequester(focus).focusable().semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Column(Modifier.selectableGroup()) {
        for ((name, value) in options) FieldLedgerRadioRow(value == selected, { onSelect(value) }) { Text(name) }
    }
}
