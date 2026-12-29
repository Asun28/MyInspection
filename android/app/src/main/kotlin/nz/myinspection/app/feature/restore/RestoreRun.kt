package nz.myinspection.app.feature.restore

import androidx.compose.runtime.*
import nz.myinspection.app.export.backup.DocumentAccess
import nz.myinspection.app.feature.backup.*
import nz.myinspection.core.application.*

/** The restore of the process. No page owns it, so a check goes on when its page or its activity goes. Call its functions on the main thread.
 *  [work] runs a block on a thread of its own and catches nothing. [endProcess] ends the process at once and never returns, because the next start can replace the data.
 *  Until the process is gone, core lets no write begin and no photo file go, so the data stays as it was at the request. */
class RestoreRun(private val access: DocumentAccess, private val files: RestoreFiles, private val oneRun: OneRun,
                 private val work: (() -> Unit) -> Unit, private val endProcess: () -> Nothing) {
    sealed interface State {
        /** No backup is open. [problem] is why the last one is not. With [filesStay], files of a backup can still be in the app. */
        data class Closed(val problem: RestoreProblem? = null, val filesStay: Boolean = false) : State
        data object Checking : State
        /** The user cancelled, and the app deletes what it unpacked. */
        data object Cancelling : State
        /** The backup [name] is good and waits for the user. [backup] is the object that core gave, because core accepts no equal one later.
         *  [problem] is why the last request does not stand. */
        data class Ready(val backup: CheckedBackup.Ready, val name: String?, val problem: RestoreProblem? = null) : State
        /** The app asks for the restore. If the request can stand, the process ends in this state. */
        data object Committing : State
    }

    var state: State by mutableStateOf(State.Closed()); private set
    /** The password of the latest check. That check can still need it. */
    private var latest: RunPassword? = null

    /** Checks the backup [uri] and takes over [runPassword]. While another backup is open, it changes no state and returns false. */
    fun check(uri: String, name: String?, runPassword: RunPassword): Boolean {
        val before = change(State.Checking) { it is State.Closed } as? State.Closed ?: run { if (runPassword !== latest) runPassword.close(); return false }
        return oneRun.start(runPassword, begin = { latest = runPassword }, body = { password ->
            // A provider throws other exceptions than an IOException too, for example if the user removed the permission.
            val archive = try { CancellableDocument.open(::isCancelled) { access.openForRead(uri) } } catch (_: Exception) { null }
            // Core has read what it needs, so a document that does not close changes no answer.
            archive?.let { try { files.check(it, password.characters) } finally { runCatching { it.close() } } }
        }, end = { result ->
            val next = result.fold(
                { it?.state(name) ?: State.Closed(RestoreProblem.SOURCE_UNAVAILABLE, before.filesStay) }, // The staging folder is as it was.
                { State.Closed(RestoreProblem.UNEXPECTED, filesStay = !clear()) },
            )
            if (change(next) { it == State.Checking } != State.Checking) state = State.Closed(filesStay = !clear())
        }).also { started -> if (!started) change(before) { true } } // The last check shows its state a moment before another one can start.
    }

    /** Deletes the unpacked data. A check stops soon, also if the provider of its document does not answer. Once the app asks for the restore, there is no way back. */
    fun cancel() {
        val before = change(State.Cancelling) { it == State.Checking || it is State.Ready }
        if (before is State.Ready) work { state = State.Closed(filesStay = !clear()) }
    }

    /** Asks for the restore, after the user confirmed it. */
    fun commit() {
        val ready = change(State.Committing) { it is State.Ready } as? State.Ready ?: return
        work {
            // After an exception nobody knows whether the request stands, so that is no problem that the user can solve here.
            val problem = try { requestProblem(files.request(ready.backup)) } catch (_: Throwable) { null }
            state = ready.copy(problem = problem ?: endProcess())
        }
    }

    /** The question of the document. A cancel stays true until the end of its check, after the close of the document, and only then a new check can start. */
    @Synchronized private fun isCancelled() = state == State.Cancelling
    private fun CheckedBackup.state(name: String?): State = when (this) {
        is CheckedBackup.Ready -> State.Ready(this, name)
        is CheckedBackup.Refused -> State.Closed(reason.problem(), filesStay)
        is CheckedBackup.Unusable -> State.Closed(check.problem(), filesStay)
    }
    private fun clear() = runCatching { files.clear() }.getOrDefault(false)
    /** Looks at the state and changes it in one step, because the end of a check and a cancel can meet. Returns the state before. */
    @Synchronized private fun change(to: State, ifNow: (State) -> Boolean): State = state.also { if (ifNow(it)) state = to }
}
