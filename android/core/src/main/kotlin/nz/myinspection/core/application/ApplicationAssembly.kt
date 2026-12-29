package nz.myinspection.core.application

import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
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
    private var retired = false

    /** The one DraftDiscard of the process; a second instance would hold a second lock and Undo window. The window runs on the monotonic nanoTime. */
    internal val draftDiscard = DraftDiscard(database, clock, ClockMs { System.nanoTime() / 1_000_000 })

    /** Held by a backup while it needs the photo files, or by one photo cleanup. A semaphore, so that a call on the thread that holds it does not pass. */
    internal val photoFiles = Semaphore(1)

    /** Runs [block] while no photo cleanup deletes a file. It first waits for a running cleanup. [block] calls its parameter when it needs the photo files no longer. */
    internal fun <T> keepingPhotoFiles(block: (release: () -> Unit) -> T): T {
        photoFiles.acquireUninterruptibly()
        val held = AtomicBoolean(true)
        val release = { if (held.getAndSet(false)) photoFiles.release() }
        return try { block(release) } finally { release() }
    }

    /** Runs [block] unless the assembly is retired; a retired assembly returns [GatedWrite.Closed]. */
    internal fun <T> gatedWrite(block: () -> T): GatedWrite<T> =
        if (synchronized(this) { retired }) GatedWrite.Closed else GatedWrite.Done(block())

    /** Closes the gate for good, for example before a restore; the caller assembles again afterwards. */
    fun retire(): Unit = synchronized(this) { retired = true }

    /** Stub: it asks at once and waits for nothing. */
    fun requestRestore(limitMs: Long, request: () -> RestoreRequest): RestoreRequest? = request()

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
