package nz.myinspection.app.media

import java.io.File
import nz.myinspection.core.application.PhotoRun

/** RED stub: it reads nothing. */
@Suppress("UNUSED_PARAMETER", "UnusedReceiverParameter")
internal fun <T : Any> PhotoRuntimeStorage.readStored(photoRun: PhotoRun, photoId: String, read: (File) -> T?): T? = null
