package nz.myinspection.app.verification

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import nz.myinspection.app.feature.inspection.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*

private val item = CaptureItem("alarm", "Smoke alarm type and battery life for each alarm in the home, with the date of its last test. ".repeat(2).trim(), emptyList(), null, null, emptyList())
internal val cameraDraft = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, listOf(CaptureRoom(RoomProgress("kitchen", "K", "KITCHEN-DINING", 1, 0, false, true), listOf(item))))
internal val cameraPick = PhotoPick("kitchen", item.stableId, source = "")
internal val cameraProblem = PhotoProblem.TOO_LARGE

/** The camera page in the whole window, as in the app. Core takes no photo, so the page shows the longest message that it can have (T2-CAP2-UI-CAMERA-FIT). */
internal val cameraScenario = UiVerificationScenario("Camera message", fillsWindow = true) {
    var saves by rememberSaveable { mutableIntStateOf(0) }; var isOpen by rememberSaveable { mutableStateOf(false) }
    if (isOpen) CameraScreen(cameraPick, 1920, { _, _ -> true }, { cameraDraft }, { saves++; cameraProblem }) { isOpen = false }
    else Column { Text("Closed after $saves saves"); Button({ saves = 0; isOpen = true }) { Text("Open the camera") } }
}
