package nz.myinspection.app.feature.inspection

import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.*
import androidx.camera.view.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import nz.myinspection.app.media.*
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.core.application.CaptureDraft

private val process = java.util.UUID.randomUUID().toString()
private val scrim = Color.Black.copy(alpha = 0.64f)

/** The page `CAMERA_CAPTURE` for the room or the item of [pick]: one tap stores the part of the photo that the preview shows, and the camera stays open until Close.
 * The photo comes near [longEdge], the size that the app keeps, and in a size that [fits] the memory. [read] and [save] run off the main thread. The page retains [save], so it holds no activity. In a new process the page closes, because only stored photos outlive the old one. */
@Composable
fun CameraScreen(pick: PhotoPick, longEdge: Int, fits: (Int, Int) -> Boolean, read: suspend () -> CaptureDraft?, save: suspend (TakenPhoto) -> PhotoProblem?, onClose: () -> Unit) {
    val page = retain { CameraPage(CoroutineScope(Dispatchers.Main), System::currentTimeMillis, save = save) }
    val opened = rememberSaveable { process }
    LaunchedEffect(page.isClosed) { if (page.isClosed || opened != process) onClose() }
    BackHandler(onBack = page::close)
    val draft by produceState<CaptureDraft?>(null) { value = read() }
    val context = LocalContext.current; val owner = LocalLifecycleOwner.current
    val camera = remember { LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        imageCaptureResolutionSelector = ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy(Size(longEdge, longEdge * 3 / 4), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
            .setResolutionFilter { sizes, _ -> sizes.filter { fits(it.width, it.height) }.ifEmpty { listOf(sizes.minBy { it.width * it.height }) } }.build()
    } }
    val preview = remember { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; controller = camera } } // it gives its view port to the camera, so the crop rectangle of a photo is the part on the screen
    var isStreaming by remember { mutableStateOf(false) }
    var isOpen by remember { mutableStateOf(false) } // false also when another app takes the camera away, while the stream still reads as running
    val isLive = isStreaming && isOpen
    val isLate by produceState(false, isLive) { value = false; if (!isLive) { delay(5_000); value = true } } // CameraX tries on
    DisposableEffect(owner) {
        val state = Observer<CameraState> { isOpen = it.type == CameraState.Type.OPEN }
        val stream = Observer<PreviewView.StreamState> { isStreaming = it == PreviewView.StreamState.STREAMING; if (isStreaming) camera.cameraInfo?.cameraState?.observe(owner, state) }
        preview.previewStreamState.observe(owner, stream); camera.bindToLifecycle(owner)
        onDispose { preview.previewStreamState.removeObserver(stream); camera.cameraInfo?.cameraState?.removeObserver(state); camera.unbind() }
    }
    val (shutter, again) = remember { List(2) { FocusRequester() } } // both can have the focus also after a touch, when Android gives a button none
    LaunchedEffect(page.isBusy) { if (!page.isBusy && page.failed != null) again.requestFocus() else if (page.isAdded) shutter.requestFocus() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView({ preview }, Modifier.fillMaxSize().clipToBounds().clearAndSetSemantics {}) // it scales the picture beyond its own edges, and that part is not stored
        Column(horizontalAlignment = Alignment.CenterHorizontally) { // Close and the shutter keep their size, and the message gets the room between them
            Row(Modifier.fillMaxWidth().background(scrim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(page::close, Modifier.heightIn(min = 48.dp)) { Text("Close", color = Color.White) }
                draft.target(pick)?.let { Text(it, Modifier.semantics { heading() }, Color.White, overflow = TextOverflow.Ellipsis, maxLines = 2, style = MaterialTheme.typography.titleMedium) }
            }
            Box(Modifier.weight(1f).padding(horizontal = 16.dp), Alignment.BottomCenter) {
                page.message(isLate) { draft.failure(pick, it) }?.let { Surface(shape = MaterialTheme.shapes.medium, color = scrim, contentColor = Color.White) {
                    val scroll = rememberScrollState()
                    LaunchedEffect(scroll.maxValue) { if (page.failed != null) scroll.scrollTo(scroll.maxValue) } // Try again is at the end
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fades(scroll).verticalScroll(scroll)) {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        if (page.failed != null && !page.isBusy) FieldLedgerPrimaryButton(page::retry, Modifier.focusRequester(again).focusProperties { canFocus = true }) { Text("Try again") }
                    }
                } }
            }
            val isReady = isLive && page.canTake // a tap that comes too early does nothing, and the button keeps the focus
            Box(Modifier.padding(16.dp).size(72.dp).focusRequester(shutter).focusProperties { canFocus = true }.clip(CircleShape).clickable(role = Role.Button) { if (isReady) page.take(camera::photo) }
                .semantics { contentDescription = "Take photo"; if (!isReady) disabled() }
                .border(4.dp, Color.White, CircleShape).background(scrim, CircleShape).padding(10.dp).background(if (isReady) Color.White else Color.Gray, CircleShape))
        }
    }
}

/** Lets the content fade at each edge where [scroll] goes on, so a cut message shows that it has more. */
private fun Modifier.fades(scroll: ScrollState): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
    drawContent(); fun edge(rest: Int) = if (rest > 0) Color.Transparent else Color.Black
    val fade = (32.dp.toPx() / size.height).coerceAtMost(0.5f) // more than the space between two lines, so it always reaches letters
    drawRect(Brush.verticalGradient(0f to edge(scroll.value), fade to Color.Black, 1 - fade to Color.Black, 1f to edge(scroll.maxValue - scroll.value)), blendMode = BlendMode.DstIn)
}

/** One photo in memory, or null when the camera took none. Its turn follows the way the user holds the device, also when the screen does not turn. */
private suspend fun CameraController.photo(takenAtMs: Long): TakenPhoto? = CompletableDeferred<TakenPhoto?>().also { photo ->
    fun ImageProxy.taken() = TakenPhoto(planes[0].buffer.run { ByteArray(remaining()).also(::get) }, imageInfo.rotationDegrees, takenAtMs, cropRect.run { PhotoCut(left, top, right, bottom) })
    val answer = object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) { photo.complete(runCatching { image.use { it.taken() } }.getOrNull()) }
        override fun onError(exception: ImageCaptureException) { photo.complete(null) }
    }
    runCatching { takePicture(Dispatchers.IO.asExecutor(), answer) }.onFailure { photo.complete(null) } // it throws before the camera is ready
}.await()
