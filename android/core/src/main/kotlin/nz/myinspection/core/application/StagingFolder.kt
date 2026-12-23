package nz.myinspection.core.application

import java.io.*
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.ConcurrentHashMap

/** A private folder for the unfinished files of one run. A run deletes all it finds there, so nothing else may be kept in it.
 *  One StagingFolder at a time holds the folder, until [close]. The app has one process, so the claim is kept in memory. Blocking: call it off the main thread. */
class StagingFolder private constructor(val folder: File, private val key: File, private val deleteEntry: (Path) -> Unit) : AutoCloseable {
    private var working = false

    /** Runs [work] in the empty folder. If [work] throws, the folder is deleted and the failure goes on. It gets a suppressed IOException if a file stays. */
    @Synchronized fun <T> fill(work: (File) -> T): T {
        if (!clear()) throw IOException("files of an earlier run stay in the staging folder")
        try {
            working = true
            Files.createDirectories(folder.toPath())
            return work(folder)
        } catch (failure: Throwable) {
            if (!delete(folder.toPath())) failure.addSuppressed(IOException("files stay in the staging folder"))
            throw failure
        } finally { working = false }
    }

    /** Deletes the folder with all in it. Returns false if something stays. */
    @Synchronized fun clear(): Boolean { check(!working && claimed[key] === this) { "closed, or the work runs" }; return delete(folder.toPath()) }

    /** Gives the folder free for another run, after the work ended. It deletes nothing. */
    @Synchronized override fun close() { check(!working) { "the work runs" }; claimed.remove(key, this) }

    /** Goes on after an entry that it cannot delete. It deletes a link itself, never what the link points to. */
    private fun delete(path: Path): Boolean = try {
        val entry = Files.readAttributes(path, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        // A junction of Windows is a directory and "other".
        if (entry.isDirectory && !entry.isOther) Files.newDirectoryStream(path).use { inner -> inner.forEach { delete(it) } }
        deleteEntry(path)
        true
    } catch (_: NoSuchFileException) { true } catch (_: Exception) { false }

    companion object {
        private val claimed = ConcurrentHashMap<File, StagingFolder>()

        /** Returns null while another StagingFolder holds [folder]. Throws an IOException if a parent folder cannot be resolved. */
        fun claim(folder: File): StagingFolder? = claim(folder) { Files.delete(it) }
        internal fun claim(folder: File, deleteEntry: (Path) -> Unit): StagingFolder? {
            val plain = folder.absoluteFile.toPath().normalize().toFile() // without "." and "..", which would hide a link
            val key = File(real(plain.parentFile.toPath()).toFile(), plain.name)
            return StagingFolder(plain, key, deleteEntry).takeIf { claimed.putIfAbsent(key, it) == null }
        }
        /** The path without links. A part that does not exist yet keeps its name. File.canonicalFile keeps a junction of Windows. */
        private fun real(path: Path): Path = if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) real(path.parent).resolve(path.fileName) else path.toRealPath()
    }
}
