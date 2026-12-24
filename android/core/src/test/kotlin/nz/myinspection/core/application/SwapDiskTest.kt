package nz.myinspection.core.application

import java.io.*
import java.nio.file.*
import kotlin.test.*

/** The process ends here. No code of the app catches it, and no later file operation of that process works. */
internal class ProcessEnd : Error()
internal enum class Fault { PROCESS_ENDS, FAILS, FAILS_AFTER_ITS_WORK, ALL_FAIL_FROM_HERE }

internal const val READ = "read"
internal val SIDE_FILES = listOf("-journal", "-wal", "-shm")
/** Files beside the live data that a restore leaves alone. */
internal val OTHER_DATA = mapOf("files/reports/r.pdf" to "report", "databases/other.db" to "other")
internal val OLD_DATA = (SIDE_FILES + "").associate { "databases/myinspection.db$it" to "old$it" } + listOf("a", "b").associate { "files/media/photos/$it.jpg" to "old $it" } + OTHER_DATA
internal val NEW_DATA = mapOf("databases/myinspection.db" to "new", "files/media/photos/a.jpg" to "new a", "files/media/photos/c.jpg" to "new c") + OTHER_DATA

/** The private storage of a phone in a temporary folder. Each file operation on it is numbered, so that each can fail or be the last one of the process. */
internal class SwapFixture : AutoCloseable {
    val root: File = Files.createTempDirectory("swap-").toFile()
    val database = File(root, "databases/myinspection.db"); val media = File(root, "files/media"); val journal = File(root, "no_backup/restore-journal")
    val run = File(journal, "run"); val old = File(run, "old")
    val log = mutableListOf<String>(); var fault: Fault? = null; var at = 0
    /** Folders with a rename that no sync has followed. */
    val unsynced = mutableSetOf<File>() // It outlives a process, because only a sync makes a rename safe from a power cut.
    val disk = object : SwapDisk({}) {
        override fun present(file: File) = step(READ) { super.present(file) }
        override fun rename(from: File, to: File) = change("rename ${from.name}", from, to) { super.rename(from, to) }
        override fun createFolder(folder: File) = change("create ${folder.name}", folder) { super.createFolder(folder) }
        override fun sync(folder: File) = step("sync ${folder.name}") { unsynced -= folder }
        override fun delete(entry: Path) = change("delete ${entry.fileName}") { assertFalse(run.exists(), "a swap without an end deletes nothing"); super.delete(entry) }
    }
    private fun change(name: String, vararg files: File, work: () -> Unit) = step(name) {
        assertEquals(emptySet(), unsynced, "each earlier step is on the disk before $name"); work(); unsynced += files.map { it.parentFile }
    }
    fun <T> step(name: String, work: () -> T): T {
        val hit = if (log.size + 1 == at || log.size >= at && fault == Fault.ALL_FAIL_FROM_HERE) fault else null
        if (fault == Fault.PROCESS_ENDS && log.size >= at) throw ProcessEnd()
        log += name
        if (hit == Fault.FAILS || hit == Fault.ALL_FAIL_FROM_HERE) throw IOException(name)
        return work().also { if (hit == Fault.PROCESS_ENDS) throw ProcessEnd() else if (hit != null) throw IOException("after $name") }
    }
    /** Puts the old data in the live place and the unpacked data into [folder]. */
    fun prepare(folder: File) {
        for ((path, text) in OLD_DATA) write(File(root, path), text)
        for ((path, text) in NEW_DATA - OTHER_DATA.keys) write(File(folder, path.substringAfter('/')), text)
    }
    fun write(file: File, text: String) = file.apply { parentFile.mkdirs(); writeText(text) }
    fun texts(folder: File) = folder.walk().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it.readText() }
    /** What the app reads and writes: the database with its side files, the media folder, and [OTHER_DATA]. */
    fun live() = texts(root).filterKeys { !it.startsWith("no_backup") }
    /** One start of the app in a new process. Null: the process ended before [work] did. */
    fun <T> start(work: () -> T): T? { log.clear(); return try { work() } catch (_: ProcessEnd) { null } }
    override fun close() { root.deleteRecursively() }
}

/** A junction on Windows, which needs no privilege, and a symbolic link elsewhere. [to] can be absent. */
internal fun link(at: File, to: File) {
    if (File.separatorChar == '/') Files.createSymbolicLink(at.toPath(), to.toPath()) else assertEquals(0, ProcessBuilder("cmd", "/c", "mklink", "/J", at.path, to.path).start().waitFor())
}

class SwapDiskTest {
    @Test fun `a move renames a file or a folder and syncs its new folder, then its old one`(): Unit = SwapFixture().use { phone ->
        phone.prepare(phone.run); phone.old.mkdirs()
        for (file in listOf(phone.database, phone.media, File(phone.media, "none"))) phone.disk.moveIfPresent(file, File(phone.old, file.name))
        phone.disk.move(phone.run, File(phone.journal, "end"))
        assertEquals(listOf("rename myinspection.db", "sync old", "sync databases", "rename media", "sync old", "sync files", "rename run", "sync restore-journal"), phone.log.filter { it != READ })
        val moved = OLD_DATA.filterKeys { it == "databases/myinspection.db" || "media" in it }; val new = NEW_DATA - OTHER_DATA.keys
        assertEquals(OLD_DATA - moved.keys, phone.live())
        assertEquals(moved.mapKeys { "end/old/" + it.key.substringAfter('/') } + new.mapKeys { "end/" + it.key.substringAfter('/') }, phone.texts(phone.journal))
    }

    @Test fun `a move replaces nothing, and a file whose existence cannot be read stops it`(): Unit = SwapFixture().use { phone ->
        phone.prepare(phone.run); phone.old.mkdirs()
        val before = phone.texts(phone.root); val disk = SwapDisk { fail("nothing was renamed") }
        val unreadable = File(phone.old, "x".repeat(300)) // No file system takes this name, and none says that the file is absent.
        for (target in listOf(File(phone.run, "myinspection.db"), phone.old, unreadable)) assertFailsWith<IOException>(target.name) { disk.move(phone.database, target) }
        assertFailsWith<IOException> { disk.moveIfPresent(unreadable, File(phone.old, "new")) }; assertFailsWith<IOException> { disk.move(File(phone.media, "none"), File(phone.old, "new")) }
        assertEquals(before, phone.texts(phone.root))
        assertEquals(listOf(true, true, false), listOf(phone.database, phone.media, File(phone.media, "none")).map(disk::present))
        val link = File(phone.old, "link"); link(link, File(phone.old, "gone")); assertTrue(disk.present(link), "a link to an absent folder")
    }
}
