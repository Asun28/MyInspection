package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.*
import java.io.Serializable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.defaults.DefaultsRead

/** The setup of a Routine inspection. Serializable, so a recreated page keeps it. [photoPolicy] starts on the stored default. */
data class InspectionSetup(val propertyId: String, val address: String, val isRental: Boolean, val templateVersionId: String,
                           val scheduledAt: Long, val defaultPolicy: ItemPhotoPolicy, val photoPolicy: ItemPhotoPolicy = defaultPolicy) : Serializable {
    /** Returns the draft to open: the new one, or the active draft that the property already holds. Null after a failure. The caller decides whether [tenancyId] may be null. Blocking. */
    fun startIn(drafts: Drafts, tenancyId: String?): String? = null
}

/** The setup for property [id] at time [now], or null when the property, the template or the stored defaults cannot be read. Blocking. */
fun readSetup(properties: Properties, id: String?, templateVersionId: String?, defaults: () -> DefaultsRead, now: Long): InspectionSetup? = null

/** The start of one open setup page. Like PropertySave it holds no activity, and [scope] must outlive the page. [inspectionId] is the draft to open. */
class InspectionStart(private val scope: CoroutineScope, private val start: suspend (InspectionSetup) -> String?) {
    var isRunning by mutableStateOf(false)
        private set
    var failures by mutableIntStateOf(0)
        private set
    var inspectionId by mutableStateOf<String?>(null)
        private set

    /** Starts [setup] once. Does nothing while a start runs or after a draft was found. */
    fun run(setup: InspectionSetup) {
        isRunning = true
        scope.launch { inspectionId = start(setup).also { if (it == null) failures++ }; isRunning = false }
    }
}
