package nz.myinspection.core.application

import java.io.File
import java.nio.file.Path

/** Stub for the RED of A7: it gives each claim, deletes nothing and only runs the work. */
class StagingFolder private constructor(val folder: File) : AutoCloseable {
    fun <T> fill(work: (File) -> T): T = work(folder)
    fun clear(): Boolean = true
    override fun close() {}

    companion object {
        fun claim(folder: File): StagingFolder? = StagingFolder(folder)
        @Suppress("UNUSED_PARAMETER") internal fun claim(folder: File, deleteEntry: (Path) -> Unit): StagingFolder? = claim(folder)
    }
}
