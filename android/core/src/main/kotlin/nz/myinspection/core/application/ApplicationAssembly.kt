package nz.myinspection.core.application

import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit.NANOSECONDS
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantReadWriteLock
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator

/** What a startup recovery task reports after it runs. */
enum class RecoveryStatus { COMPLETED, PENDING, FAILED }

/** A recovery step, such as a restore journal, that must complete before the database opens. */
interface StartupRecoveryTask {
    val name: String
    fun run(): RecoveryStatus
}

sealed interface AssemblyResult {
    class Ready internal constructor(val assembly: ApplicationAssembly) : AssemblyResult

    /** Recovery task [task] reported [status]; the database stays closed. */
    data class Maintenance(val task: String, val status: RecoveryStatus) : AssemblyResult
}

/** Result of a write that runs through the assembly gate. */
internal sealed interface GatedWrite<out T> {
    data class Done<T>(val value: T) : GatedWrite<T>
    data object Closed : GatedWrite<Nothing>
}

/** The one assembly root: one database (TD10), clock and id source; commands write only through [gatedWrite]. */
class ApplicationAssembly private constructor(
    internal val database: MyInspectionDatabase,
    internal val clock: ClockMs,
    internal val ids: Uuid7Generator,
) {
    /** Each write holds the read lock, so writes run beside each other. A restore takes the write lock, so it runs alone. */
    private val writes = ReentrantReadWriteLock()
    @Volatile private var retired = false

    /** The one DraftDiscard of the process; a second instance would hold a second lock and Undo window. The window runs on the monotonic nanoTime. */
    internal val draftDiscard = DraftDiscard(database, clock, ClockMs { System.nanoTime() / 1_000_000 })

    /** Held by a backup while it needs the photo files, by one photo cleanup, or by a restore. A semaphore, so that a call on the thread that holds it does not pass. */
    internal val photoFiles = Semaphore(1)

    /** Runs [block] while no photo cleanup deletes a file. It first waits for a running cleanup. [block] calls its parameter when it needs the photo files no longer. */
    internal fun <T> keepingPhotoFiles(block: (release: () -> Unit) -> T): T {
        photoFiles.acquireUninterruptibly()
        val held = AtomicBoolean(true)
        val release = { if (held.getAndSet(false)) photoFiles.release() }
        return try { block(release) } finally { release() }
    }

    /** Runs [block] unless the assembly is retired; a retired assembly returns [GatedWrite.Closed], and so does one that asks for a restore.
     *  It never waits for the restore, because a photo cleanup comes here while it holds [photoFiles], which the restore waits for. */
    internal fun <T> gatedWrite(block: () -> T): GatedWrite<T> {
        if (!writes.readLock().tryLock()) return GatedWrite.Closed
        return try { if (retired) GatedWrite.Closed else GatedWrite.Done(block()) } finally { writes.readLock().unlock() }
    }

    /** Closes the gate for good. It does not wait for a write that runs. */
    fun retire() { retired = true }

    /** Calls [request] after each gated write and each photo cleanup that began has ended, and while no other one starts. A save of a photo that begins just then gets Unavailable and leaves no file.
     *  Null: something still wrote after [limitMs]. Then [request] was not called. After null, LOW_STORAGE and NOT_ASKED the app writes on, and also after an InterruptedException of the wait.
     *  After any other end the gate stays closed, because the next start can replace the data. Then the caller ends the process. Blocking: call it off the main thread. */
    fun requestRestore(limitMs: Long, request: () -> RestoreRequest): RestoreRequest? {
        val end = System.nanoTime() + limitMs * 1_000_000
        if (!writes.writeLock().tryLock(end - System.nanoTime(), NANOSECONDS)) return null
        try {
            if (!photoFiles.tryAcquire(end - System.nanoTime(), NANOSECONDS)) return null
            var writeOn = false
            try { return request().also { writeOn = it == RestoreRequest.LOW_STORAGE || it == RestoreRequest.NOT_ASKED } }
            finally { if (writeOn) photoFiles.release() else retire() }
        } finally { writes.writeLock().unlock() }
    }

    companion object {
        /** Runs [recovery] in list order, then opens the database once if every task reports COMPLETED. */
        fun assemble(recovery: List<StartupRecoveryTask>, openDatabase: () -> MyInspectionDatabase, clock: ClockMs,
                     ids: Uuid7Generator): AssemblyResult {
            for (task in recovery) {
                val status = task.run()
                if (status != RecoveryStatus.COMPLETED) return AssemblyResult.Maintenance(task.name, status)
            }
            return AssemblyResult.Ready(ApplicationAssembly(openDatabase(), clock, ids))
        }
    }
}
