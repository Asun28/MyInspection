package nz.myinspection.app

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.myinspection.app.platform.composition.AppServices
import nz.myinspection.app.platform.composition.CompositionResult

/** Android deletes the database and the photos with the data of the app, so each closed screen says this. */
private const val KEEP_DATA = "Don’t clear the app’s data or uninstall the app: that deletes the records on this device."
internal const val MAINTENANCE_TEXT = "A recovery step has not finished. Your inspection records stay closed until it does. $KEEP_DATA"
internal const val NOT_OPENED_TEXT = "This error did not delete any records. $KEEP_DATA"

/** What the root of the app shows. */
sealed interface RootState {
    data object Opening : RootState
    /** A recovery task did not complete, so the records stay closed. */
    data object Maintenance : RootState
    /** SQLite could not open or read the database, so the app shows no record. */
    data object NotOpened : RootState
    data class Host(val services: AppServices) : RootState
}

internal fun rootStateOf(result: CompositionResult): RootState = when (result) {
    is CompositionResult.Maintenance -> RootState.Maintenance
    is CompositionResult.Ready -> RootState.Host(result.services)
}

/** One attempt to open the app. Only an SQLite error gives [RootState.NotOpened]; every other error ends the app. */
internal fun openRoot(compose: () -> CompositionResult): RootState =
    try { rootStateOf(compose()) } catch (_: SQLiteException) { RootState.NotOpened }

/** Composes the app off the main thread, and shows [host] with its services, or why the records are closed with `Try again`. */
@Composable
fun AppRoot(compose: () -> CompositionResult, host: @Composable (AppServices) -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    // Compose drops a retained value that no content takes in the first frame of a new activity. So the host must be in that frame.
    var state by retain { mutableStateOf<RootState>(RootState.Opening) }
    LaunchedEffect(attempt) {
        if (state is RootState.Host) return@LaunchedEffect
        state = RootState.Opening
        state = withContext(Dispatchers.IO) { openRoot(compose) }
    }
    when (val shown = state) {
        RootState.Opening -> Unit
        RootState.Maintenance -> ClosedScreen("Records are closed", MAINTENANCE_TEXT, onTryAgain = { attempt++ })
        RootState.NotOpened -> ClosedScreen("Couldn’t open your records", NOT_OPENED_TEXT, onTryAgain = { attempt++ })
        is RootState.Host -> host(shown.services)
    }
}

@Composable
private fun ClosedScreen(title: String, text: String, onTryAgain: () -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Text(text, style = MaterialTheme.typography.bodyLarge)
        Button(onTryAgain, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Try again") }
    }
}
