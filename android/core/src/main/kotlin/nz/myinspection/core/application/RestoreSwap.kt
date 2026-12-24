package nz.myinspection.core.application

import java.io.File
import nz.myinspection.core.application.RestoreEnd.*

/** How a restore ended. RESTORED: the data of the backup counts. NOT_RESTORED: the old data is back in its place. */
enum class RestoreEnd { RESTORED, NOT_RESTORED }

/**
 * Replaces the live data by the data of a backup before the app opens its database. [journal] holds at most one entry, and its name is the state:
 * "run", a start began the replacement and the old data counts; or a [RestoreEnd], and all in it is waste. "run" holds the new data, and "old" in it takes the old data.
 * The new data counts from one moment on: the rename of "run" to RESTORED. A start that finds "run" goes back.
 * PENDING: something cannot be read, renamed or synced. Then no file was deleted, and no database may open.
 */
class RestoreSwap internal constructor(private val database: File, private val media: File, private val journal: File, private val disk: SwapDisk) : StartupRecoveryTask {
    override val name = "restore-journal"
    private val run = File(journal, "run"); private val old = File(run, "old")
    /** The database comes last, because its place says whose side files are in the live folder. */
    private val databaseFiles = listOf("-journal", "-wal", "-shm", "").map { database.name + it }

    /** The end of the last restore. Its empty folder keeps it for the next starts. */
    var end: RestoreEnd? = null; private set
    /** Something could not be deleted, so data that no longer counts is still in the app. The next start tries again. */
    var filesStay = false; private set

    override fun run(): RecoveryStatus = RecoveryStatus.COMPLETED // Stub for the RED run.
}
