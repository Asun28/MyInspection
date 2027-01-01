package nz.myinspection.app.media

import java.io.File
import java.io.IOException
import java.util.UUID
import nz.myinspection.core.media.*

/** The name that StreamFileStager gives a photo until the photo gets its own name. File.createTempFile adds the digits. */
private val unfinished = Regex("(.+\\.jpg)-[0-9]+\\.tmp")

/** Deletes the unfinished photos that a save left when the app ended in its middle, with or without a marker. The app shows them nowhere.
 * It takes the lock of a save, so no file of a running save goes. It lists no folder that is a link. False when a folder could not be read or a file could not be deleted; each other one still goes. Blocking: call it in the photo cleanup, which holds the photo files. */
internal fun PhotoRuntimeStorage.clearLeftovers(list: (File) -> Array<String>? = File::list, delete: (root: File, relPath: String) -> Boolean = NoFollowLeafDeletion::delete): Boolean = synchronized(onePhoto) {
    var isClear = true
    fun <T : Any> attempt(step: () -> T?): T? = (try { step() } catch (_: IOException) { null } catch (_: SecurityException) { null }).also { if (it == null) isClear = false }
    fun entries(folder: String): List<String> = attempt {
        if (!NoFollowLeafDeletion.isSafe(mediaRoot, folder + UUID.randomUUID())) emptyList() // isSafe checks the folders above a name, and no file or folder has this new name
        else File(mediaRoot, folder).let { file -> list(file)?.map { folder + it } ?: if (file.exists()) null else emptyList() } // File.list gives null for a folder that it cannot read
    }.orEmpty()
    val files = (1..3).fold(entries("")) { found, _ -> found.flatMap { entries("$it/") } }.filter { path -> unfinished.matchEntire(path)?.let { MediaPaths.isPhotoRelPathShape(it.groupValues[1]) } == true }
    files.forEach { path -> attempt { (!NoFollowLeafDeletion.isSafe(mediaRoot, path) || delete(mediaRoot, path)).takeIf { it } } }
    isClear
}
