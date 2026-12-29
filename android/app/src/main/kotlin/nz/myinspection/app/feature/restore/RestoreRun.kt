package nz.myinspection.app.feature.restore

import androidx.compose.runtime.*
import nz.myinspection.app.export.backup.DocumentAccess
import nz.myinspection.app.feature.backup.*
import nz.myinspection.core.application.*

/** The restore of the process. No page owns it, so a check goes on when its page or its activity goes. Call its functions on the main thread. */
class RestoreRun(private val access: DocumentAccess, private val files: RestoreFiles, private val oneRun: OneRun) {
    sealed interface State {
        /** No backup is open. [problem] is why the last one is not. With [filesStay], files of a backup can still be in the app. */
        data class Closed(val problem: RestoreProblem? = null, val filesStay: Boolean = false) : State
        data object Checking : State
        /** The backup [name] is good and waits for the user. [backup] is the object that core gave, because core accepts no equal one later. */
        data class Ready(val backup: CheckedBackup.Ready, val name: String?) : State
    }

    var state: State by mutableStateOf(State.Closed()); private set
    /** The password of the latest check. That check can still need it. */
    private var latest: RunPassword? = null

    /** Checks the backup [uri] and takes over [runPassword]. While another backup is open, it changes no state and returns false. */
    fun check(uri: String, name: String?, runPassword: RunPassword): Boolean {
        val before = state as? State.Closed ?: run { if (runPassword !== latest) runPassword.close(); return false }
        return oneRun.start(runPassword, begin = { latest = runPassword; state = State.Checking }, body = { password ->
            // A provider throws other exceptions than an IOException too, for example if the user removed the permission.
            val archive = try { access.openForRead(uri) } catch (_: Exception) { null }
            // Core has read what it needs, so a document that does not close changes no answer.
            archive?.let { try { files.check(it, password.characters) } finally { runCatching { it.close() } } }
        }, end = { result ->
            state = result.fold(
                { it?.state(name) ?: State.Closed(RestoreProblem.SOURCE_UNAVAILABLE, before.filesStay) }, // The staging folder is as it was.
                { State.Closed(RestoreProblem.UNEXPECTED, filesStay = !clear()) },
            )
        })
    }

    private fun CheckedBackup.state(name: String?): State = when (this) {
        is CheckedBackup.Ready -> State.Ready(this, name)
        is CheckedBackup.Refused -> State.Closed(reason.problem(), filesStay)
        is CheckedBackup.Unusable -> State.Closed(check.problem(), filesStay)
    }
    private fun clear() = runCatching { files.clear() }.getOrDefault(false)
}
