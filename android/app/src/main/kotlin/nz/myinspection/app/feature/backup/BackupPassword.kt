package nz.myinspection.app.feature.backup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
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
        get() = when {
            password.text.isEmpty() -> PasswordProblem.EMPTY
            !password.text.contentEquals(repeated.text) -> PasswordProblem.DIFFERENT
            else -> null
        }

    /** Empties the form and gives its password to one run. While there is a [problem] it gives null and changes nothing. */
    fun take(): RunPassword? {
        if (problem != null) return null
        val entry = password.text
        clear()
        return RunPassword(CharArray(entry.length) { entry[it] })
    }

    /** Hides and empties both entries. An undo would bring the text back, so the history goes too. */
    @OptIn(ExperimentalFoundationApi::class)
    fun clear() {
        revealed = false
        listOf(password, repeated).forEach { it.clearText(); it.undoState.clearHistory() }
    }
}

/** The password of one run. The run goes inside `use`, so that [close] overwrites the characters after a result and after an error. */
class RunPassword internal constructor(private val password: CharArray) : AutoCloseable {
    private var closed = false

    /** The array itself, no copy. Refused after [close]: an overwritten password would encrypt a backup that nobody can open. */
    val characters: CharArray get() = password.also { check(!closed) { "This password is closed." } }

    override fun close() {
        closed = true
        password.fill('\u0000')
    }
}
