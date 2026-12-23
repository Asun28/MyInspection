package nz.myinspection.app.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
