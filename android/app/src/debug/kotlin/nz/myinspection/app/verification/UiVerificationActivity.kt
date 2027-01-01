package nz.myinspection.app.verification

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.Instant
import java.time.ZoneId
import nz.myinspection.app.ui.theme.FieldLedgerTheme

/** One screen of the host. [content] draws it and passes each callback it observes to its `report` argument. With [fillsWindow] the host shows no line of its own beside it. */
class UiVerificationScenario(val name: String, val fillsWindow: Boolean = false, val content: @Composable (report: (String) -> Unit) -> Unit)

/** The host's own fixture: a lazy list, which fails in a parent of unbounded height. It reports each button tapped. */
private val hostCheck = UiVerificationScenario("Host check") { report ->
    LazyColumn(Modifier.fillMaxSize()) {
        items(40) { i -> Button(onClick = { report("Host row ${i + 1}") }) { Text("Host row ${i + 1}") } }
    }
}

/** The index: Host check, then the Schedule scenarios, Retention clear, Camera message, Notice scroll and the other Notice scenarios. */
internal val scenarios = listOf(hostCheck) + scheduleScenarios + retentionScenario + cameraScenario + noticeScrollScenario + noticeScenarios

/** The one fixed instant and zone of every fixture. An object, so that no fixture file has an initialisation cycle with this one. */
internal object FixtureClock {
    val now: Instant = Instant.parse("2026-12-21T21:00:00Z")
    val zone: ZoneId = ZoneId.of("Pacific/Auckland")
}

/**
 * Debug-only host of the Schedule, Notice, Retention and Camera emulator checks (issues 656 and 708). The debug manifest exports it with no launcher
 * entry, and a caller needs android.permission.DUMP, which adb shell holds. The release APK holds none of this package.
 */
class UiVerificationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { FieldLedgerTheme { Surface(Modifier.fillMaxSize()) { VerificationHost() } } }
    }
}

@Composable
private fun VerificationHost() {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var event by rememberSaveable { mutableStateOf("none") }
    val scenario = scenarios.firstOrNull { it.name == open }
    val back = { event = "Back from $open"; open = null }
    BackHandler(enabled = scenario != null, onBack = back)
    if (scenario?.fillsWindow == true) return Box(Modifier.fillMaxSize().safeDrawingPadding()) { scenario.content { event = it } }
    // As in MainActivity, the content clears the system bars, a cutout and the keyboard. The box has a bounded height.
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Text("UI verification", style = MaterialTheme.typography.titleLarge)
        Text("Last event: $event")
        if (scenario != null) Button(onClick = back) { Text("Back") }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (scenario != null) scenario.content { event = it } else LazyColumn {
                items(scenarios.size) { i ->
                    val s = scenarios[i]
                    Button(onClick = { open = s.name; event = "Opened ${s.name}" }) { Text(s.name) }
                }
            }
        }
    }
}
