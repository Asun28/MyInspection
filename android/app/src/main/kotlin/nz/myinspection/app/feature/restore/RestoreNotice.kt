package nz.myinspection.app.feature.restore

import android.content.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.core.application.RestoreEnd

/** Remembers that the app ended its process for a restore. The next start can then say that nothing was restored, if it finds no end. */
class RestoreMark(private val file: SharedPreferences) {
    val isSet: Boolean get() = file.all.isNotEmpty()
    fun set() { file.edit().putString("asked", "").commit() }
    fun clear(): Boolean = file.edit().clear().commit() // The answer counts, not isSet: Android clears the memory also if the file keeps the mark
    companion object { fun from(context: Context) = RestoreMark(context.getSharedPreferences("restore", Context.MODE_PRIVATE)) }
}

/** What the app says before its first page, after the start that ended a restore. It stays until the user has seen it, also in a later start. */
class RestoreNotice private constructor(val title: String, val lines: List<String>, private val forget: () -> Unit) {
    var isOpen by mutableStateOf(true); private set
    fun close() { isOpen = false; forget() }

    companion object {
        /** Null if there is nothing to say: no [end], and [mark] is not set. [forget] deletes the end. */
        fun of(end: RestoreEnd?, filesStay: Boolean, mark: RestoreMark, work: (() -> Unit) -> Unit, forget: () -> Unit): RestoreNotice? {
            if (end == null && !mark.isSet) return null
            val (title, text) = RestoreTexts.end(end)
            return RestoreNotice(title, listOfNotNull(text, RestoreTexts.UNUSED_FILES_STAY.takeIf { filesStay })) { work { if (mark.clear()) forget() } }
        }
    }
}

/** Shows [notice] while it is open, and [content] in each other case. */
@Composable
fun AfterRestore(notice: RestoreNotice?, content: @Composable () -> Unit) = if (notice == null || !notice.isOpen) content() else
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
        Text(notice.title, Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineMedium)
        notice.lines.forEach { Text(it) }
        FieldLedgerPrimaryButton(notice::close) { Text(RestoreTexts.SEEN) }
    }
