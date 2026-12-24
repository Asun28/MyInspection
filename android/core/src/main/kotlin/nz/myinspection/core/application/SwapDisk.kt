package nz.myinspection.core.application

import java.io.*
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes

/** The file operations of a restore that replaces the live data. Each one does its work or throws an exception. [syncDirectory] forces the entries of a folder to the disk. */
internal open class SwapDisk(private val syncDirectory: (File) -> Unit) {
    /** False only if the file is provably absent. A link counts as present. A file whose existence cannot be read is an IOException. */
    open fun present(file: File): Boolean = try {
        Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        true
    } catch (_: NoSuchFileException) { false }
    protected open fun rename(from: File, to: File) { Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE) }
    open fun createFolder(folder: File) { Files.createDirectory(folder.toPath()) }
    open fun sync(folder: File) = syncDirectory(folder)
    open fun delete(entry: Path) = Files.delete(entry)

    /** Renames a file or a folder and forces both folders to the disk, the new place first. So a power cut leaves the renames before this one or this one too, never a later one alone. */
    fun move(from: File, to: File) {
        if (present(to)) throw IOException("the target of a rename exists") // rename(2) replaces a file, and an empty folder, without an error.
        rename(from, to)
        sync(to.parentFile)
        if (from.parentFile != to.parentFile) sync(from.parentFile)
    }
    fun moveIfPresent(from: File, to: File) { if (present(from)) move(from, to) }
}
