package nz.myinspection.core.application

import java.io.File
import nz.myinspection.core.application.RestoreEnd.*

/** How a restore ended. RESTORED: the data of the backup counts. NOT_RESTORED and LOW_STORAGE: the old data is in its place, and the unpacked data is deleted. */
enum class RestoreEnd { RESTORED, NOT_RESTORED, LOW_STORAGE }

/**
 * Replaces the live data by the data of a backup before the app opens its database. [journal] holds at most one entry, and its name is the state:
 * "ready", the user confirmed; "run", a start began the replacement and the old data counts; or a [RestoreEnd], and all in it is waste. "run" holds the new data, and "old" in it takes the old data.
 * The new data counts from one moment on: the rename of "run" to RESTORED. A start that finds "run" goes back. A start that finds "ready" uses it once: a later start would replace newer work.
 * [check] opens the new database in its live place, compares it with the new media folder and closes it. It can keep temporary files in the folder that it gets.
 * PENDING: something cannot be read, renamed or synced. Then no file was deleted, and no database may open.
 */
class RestoreSwap internal constructor(private val database: File, private val media: File, private val journal: File, private val disk: SwapDisk,
                                       private val usableBytes: () -> Long, private val check: (File) -> Boolean) : StartupRecoveryTask {
    override val name = "restore-journal"
    private val ready = File(journal, "ready"); private val run = File(journal, "run"); private val old = File(run, "old")
    /** The database comes last, because its place says whose side files are in the live folder. */
    private val databaseFiles = listOf("-journal", "-wal", "-shm", "").map { database.name + it }

    /** The end of the last restore. Its empty folder keeps it for the next starts. */
    var end: RestoreEnd? = null; private set
    /** Something could not be deleted, so data that no longer counts is still in the app. The next start tries again. */
    var filesStay = false; private set

    override fun run(): RecoveryStatus = try {
        filesStay = disk.present(journal) && !finish()
        RecoveryStatus.COMPLETED
    } catch (_: Exception) { RecoveryStatus.PENDING }

    /** Returns false if waste stays. */
    private fun finish(): Boolean {
        if (disk.present(run)) { goBack(); disk.move(run, File(journal, NOT_RESTORED.name)) }
        disk.sync(journal) // An end counts only when it is on the disk, and the process that made it can have ended before its sync.
        end = RestoreEnd.entries.find { disk.present(File(journal, it.name)) }
        return end?.let { clear(File(journal, it.name)) } ?: true
    }

    /** "old" is there before the first live file moves. A new file that is not in "run" is in the live place, because a rename has no state between the two. */
    private fun goBack() {
        syncLastRename()
        if (!disk.present(old)) return
        if (!disk.present(File(run, database.name))) for (name in databaseFiles) disk.moveIfPresent(File(database.parentFile, name), File(run, name))
        if (!disk.present(File(run, media.name))) disk.moveIfPresent(media, File(run, media.name))
        for (name in databaseFiles) disk.moveIfPresent(File(old, name), File(database.parentFile, name))
        disk.moveIfPresent(File(old, media.name), media)
    }

    /** The process that began can have ended between a rename and its sync. The folder that got the file is synced first, as in [SwapDisk.move], so that no power cut takes both its names. */
    private fun syncLastRename() {
        // The live files leave and come back in this order, so the first one tells whether they were on the way to "old" or back.
        val first = (databaseFiles.map { File(database.parentFile, it) } + media).find { disk.present(it) || disk.present(File(old, it.name)) }
        val toOld = first != null && disk.present(File(old, first.name))
        val toRun = databaseFiles.any { disk.present(File(run, it)) } // The new database files leave "run" before the new media, and come back before it.
        val folders = listOf(journal.parentFile, journal) + listOf(old).filter { toOld } + listOf(run).filter { toRun } + listOf(database.parentFile, media.parentFile, run, old)
        folders.distinct().filter(disk::present).forEach(disk::sync)
    }

    /** Empties [folder] and keeps it, because its name is the result. Returns false if something stays. */
    private fun clear(folder: File): Boolean = try {
        folder.listFiles()!!.map { entry -> StagingFolder.claim(entry, disk::delete)!!.use { it.clear() } }.all { it }
    } catch (_: Exception) { false }
}
