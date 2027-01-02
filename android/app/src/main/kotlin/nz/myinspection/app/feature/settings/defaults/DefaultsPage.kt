package nz.myinspection.app.feature.settings.defaults

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.defaults.*

enum class DefaultsControl { RADIO_GROUP, SEGMENTED, SWITCH }
/** One choice of a setting: its [words], and [pick], which changes only this setting. */
class DefaultsChoice(val words: String, val pick: (CaptureDefaults) -> CaptureDefaults) { fun isChosen(now: CaptureDefaults): Boolean = pick(now) == now }
/** One setting of the page `Defaults`, below the heading [group]. A switch has the choices on and off, in this order. */
class DefaultsRow(val group: String, val title: String, val control: DefaultsControl, val choices: List<DefaultsChoice>)

/** The settings in the order of the Defaults registry (context/DESIGN.md). */
val DEFAULTS_ROWS: List<DefaultsRow> = listOf(
    DefaultsRow("Inspection", "Inspection type", DefaultsControl.RADIO_GROUP, listOf("Routine", "Ingoing", "Exit", "Annual").map { type -> DefaultsChoice(type) { it.copy(inspectionType = type.uppercase()) } }),
    DefaultsRow("Capture", "Photo for", DefaultsControl.SEGMENTED, listOf(DefaultsChoice("Every item") { it.copy(photoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM) }, DefaultsChoice("Issues only") { it.copy(photoPolicy = ItemPhotoPolicy.ADVERSE_ONLY) })),
    DefaultsRow("Capture", "Rate OK on photo", DefaultsControl.SWITCH, listOf(true, false).map { isOn -> DefaultsChoice(if (isOn) "on" else "off") { it.copy(rateOkOnPhoto = isOn) } }),
    DefaultsRow("Compare", "Start with compare", DefaultsControl.SWITCH, listOf(true, false).map { isOn -> DefaultsChoice(if (isOn) "on" else "off") { it.copy(startWithCompare = isOn) } }),
    DefaultsRow("Compare", "Layout", DefaultsControl.SEGMENTED, listOf(DefaultsChoice("Side by side") { it.copy(compareLayout = CompareLayout.SIDE_BY_SIDE) }, DefaultsChoice("Stacked") { it.copy(compareLayout = CompareLayout.STACKED) })),
    DefaultsRow("Notice", "Delivery method", DefaultsControl.RADIO_GROUP, listOf("Ask each time", "Text message (SMS)", "Email", "Letter").zip(DefaultDeliveryMethod.entries) { words, method -> DefaultsChoice(words) { it.copy(deliveryMethod = method) } }),
    DefaultsRow("Report", "Report format", DefaultsControl.SEGMENTED, DefaultReportFormat.entries.map { format -> DefaultsChoice(format.name) { it.copy(reportFormat = format) } }),
)

/** The open page `Defaults`. Each choice is stored at once, one at a time. It holds no activity. [scope] outlives the page and runs on the main thread, where the page also calls this.
 * [read] and [write] are those of CaptureDefaultsStore, off the main thread, and do not throw. */
class DefaultsPage(private val scope: CoroutineScope, private val read: suspend () -> DefaultsRead, private val write: suspend (CaptureDefaults) -> Boolean) {
    private var stored by mutableStateOf<CaptureDefaults?>(null)
    private var next by mutableStateOf<CaptureDefaults?>(null) // on its way to the store
    private var failed by mutableStateOf<CaptureDefaults?>(null)
    /** What the controls show: the settings on their way to the store, else the stored ones. Null until they are read. */
    val shown: CaptureDefaults? get() = next ?: stored
    /** True while the page reads or writes. */
    var isBusy by mutableStateOf(false)
        private set
    /** True after a failed read or write, when the page offers `Try again`. */
    val canRetry: Boolean get() = !isBusy && (stored == null || failed != null)
    /** True when the page can leave. */
    val isClosed: Boolean get() = isClosing && next == null
    private var isClosing by mutableStateOf(false)
    init { load() }

    /** Stores [choice]. Does nothing during a read or a write, without the stored settings, or when it is chosen already. */
    fun choose(choice: DefaultsChoice) { stored?.let { if (!choice.isChosen(it)) save(it, choice.pick(it)) } }
    /** Reads again, or stores the failed choice again. */
    fun retry() { val now = stored; if (now == null) load() else failed?.let { save(now, it) } }
    /** Leaves at once. During a write it waits, and a failed write keeps the page open. */
    fun close() { isClosing = true }

    private fun load() = work { stored = (read() as? DefaultsRead.Loaded)?.defaults }
    private fun save(now: CaptureDefaults, chosen: CaptureDefaults) = work {
        failed = null; next = chosen
        if (write(chosen)) stored = chosen else { failed = chosen; write(now); isClosing = false } // Android keeps the values of a failed commit in memory, and each later read would give them
        next = null
    }

    private fun work(step: suspend () -> Unit) { if (!isBusy) { isBusy = true; scope.launch(start = CoroutineStart.UNDISPATCHED) { step(); isBusy = false } } } // starts before it returns, so a Back in the same frame waits too
}
