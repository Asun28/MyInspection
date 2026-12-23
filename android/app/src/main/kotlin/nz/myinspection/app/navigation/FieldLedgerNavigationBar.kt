package nz.myinspection.app.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The three labelled destinations. The label names the destination, so its symbol has no content description. */
@Composable
fun FieldLedgerNavigationBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            val isSelected = destination == selected
            NavigationBarItem(isSelected, { onSelect(destination) }, label = { Text(destination.root.title) },
                icon = { Icon(destination.symbol(isFilled = isSelected), contentDescription = null) })
        }
    }
}

/** The symbol in a box of 24: filled, or the outline of the same path. [Icon] replaces the black with its own tint. */
internal fun TopLevelDestination.symbol(isFilled: Boolean): ImageVector {
    val ink = SolidColor(Color.Black)
    return ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes(symbolPath), fill = ink.takeIf { isFilled }, stroke = ink.takeUnless { isFilled }, strokeLineWidth = 1.5f)
        .build()
}

/**
 * Material icons by Google: `home`, `calendar_today` changed to square corners and a slot, and `settings` in a shorter notation.
 * Source: https://github.com/google/material-design-icons/tree/10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7/src/action
 * License: Apache-2.0, https://www.apache.org/licenses/LICENSE-2.0
 */
private val TopLevelDestination.symbolPath: String get() = when (this) {
    TopLevelDestination.PROPERTIES -> "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"
    TopLevelDestination.SCHEDULE -> "M20 3h-1V1h-2v2H7V1H5v2H3v18h18V3zM7 8h10v2H7z"
    TopLevelDestination.SETTINGS -> "M19.14 12.94c.04-.3.06-.61.06-.94s-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32" +
        "c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94L14.4 2.81c-.04-.24-.24-.41-.48-.41h-3.84c-.24 0-.43.17-.47.41" +
        "L9.25 5.35c-.59.24-1.13.57-1.62.94L5.24 5.33c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58" +
        "c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94" +
        "l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22" +
        "l1.92-3.32c.12-.22.07-.47-.12-.61zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6S10.02 8.4 12 8.4s3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z"
}
