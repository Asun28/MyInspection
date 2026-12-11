package nz.myinspection.app.media

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createTempDirectory

/** Real temporary directories for the app media tests: a media root, file writes and directory aliases. */
internal class MediaTestDirs private constructor(val container: File) {
    val root: File = File(container, "media").also { check(it.mkdirs()) }
    private val aliases = mutableListOf<Path>()

    /** Writes [text] to [relPath] under [root] and returns the file. */
    fun write(relPath: String, text: String): File = File(root, relPath).also {
        it.parentFile.mkdirs()
        it.writeText(text)
    }

    /** Makes [link] a directory alias of [target]: a symbolic link, else a Windows junction. Fails, never skips. */
    fun alias(link: File, target: File) {
        try {
            aliases.add(Files.createSymbolicLink(link.toPath(), target.toPath()))
            return
        } catch (_: IOException) {
        } catch (_: UnsupportedOperationException) {
        } catch (_: SecurityException) {
        }
        check(System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) { "no directory alias on this host" }
        val process = ProcessBuilder("cmd", "/c", "mklink", "/J", link.path, target.path).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        check(process.waitFor() == 0) { "junction failed: $output" }
        aliases.add(link.toPath())
    }

    companion object {
        const val OWN_PROPERTY = "own"
        const val OTHER_PROPERTY = "other"

        /** Runs [block] in a new container; deletes the aliases first so cleanup never walks into a target. */
        fun use(block: (MediaTestDirs) -> Unit) {
            val dirs = MediaTestDirs(createTempDirectory("app-media-test-").toFile())
            try {
                block(dirs)
            } finally {
                dirs.aliases.asReversed().forEach { Files.deleteIfExists(it) }
                dirs.container.deleteRecursively()
            }
        }
    }
}
