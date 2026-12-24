package nz.myinspection.core.application

import java.io.*
import java.nio.file.*

/** Stub for the RED run. */
internal open class SwapDisk(private val syncDirectory: (File) -> Unit) {
    open fun present(file: File): Boolean = file.exists()
    protected open fun rename(from: File, to: File) {}
    open fun createFolder(folder: File) {}
    open fun sync(folder: File) = syncDirectory(folder)
    open fun delete(entry: Path) {}
    fun move(from: File, to: File) {}
    fun moveIfPresent(from: File, to: File) { if (present(from)) move(from, to) }
}
