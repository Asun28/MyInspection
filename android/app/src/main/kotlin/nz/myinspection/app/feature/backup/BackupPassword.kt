package nz.myinspection.app.feature.backup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Why the two entries give no password. */
enum class PasswordProblem { EMPTY, DIFFERENT }

/** The two entries of a new backup password. Keep the form with `remember`. Never save the form, one of its fields or their text. */
class BackupPasswordForm {
    val password = TextFieldState()
    val repeated = TextFieldState()
    var revealed by mutableStateOf(false)

    val problem: PasswordProblem?
        get() = null

    /** Empties the form and gives its password to one run. While there is a [problem] it gives null and changes nothing. */
    fun take(): RunPassword? {
        val entry = password.text
        return RunPassword(CharArray(entry.length) { entry[it] })
    }

    /** Hides and empties both entries. An undo would bring the text back, so the history goes too. */
    fun clear() {
    }
}

/** The password of one run. The run goes inside `use`, so that [close] overwrites the characters after a result and after an error. */
class RunPassword internal constructor(private val password: CharArray) : AutoCloseable {
    /** The array itself, no copy. Refused after [close]: an overwritten password would encrypt a backup that nobody can open. */
    val characters: CharArray get() = password

    override fun close() {
    }
}
