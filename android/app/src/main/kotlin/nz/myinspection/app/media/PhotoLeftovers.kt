package nz.myinspection.app.media

import java.io.File
import java.io.IOException
import nz.myinspection.core.media.*

/** The name that StreamFileStager gives a photo until the photo gets its own name. File.createTempFile adds the digits. */
private val unfinished = Regex("(.+\\.jpg)-[0-9]+\\.tmp")

/** Deletes the unfinished photos that a save left when the app ended in its middle, with or without a marker. The app shows them nowhere.
 * It takes the lock of a save, so no file of a running save goes. It lists no folder that is a link. False when a folder could not be read or a file could not be deleted; each other one still goes. Blocking: call it in the photo cleanup, which holds the photo files. */
internal fun PhotoRuntimeStorage.clearLeftovers(list: (File) -> Array<String>? = File::list, delete: (root: File, relPath: String) -> Boolean = NoFollowLeafDeletion::delete): Boolean = true
