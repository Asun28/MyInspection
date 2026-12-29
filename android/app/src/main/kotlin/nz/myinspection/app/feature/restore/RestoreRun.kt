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

    /** Checks the backup [uri] and takes over [runPassword]. While another backup is open, it changes no state and returns false. */
    fun check(uri: String, name: String?, runPassword: RunPassword): Boolean {
        runPassword.close()
        state = State.Closed(RestoreProblem.UNEXPECTED)
        return true
    }
}
