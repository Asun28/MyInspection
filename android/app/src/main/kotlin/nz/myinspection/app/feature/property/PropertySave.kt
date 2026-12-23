package nz.myinspection.app.feature.property

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The save of one open Add property page. It holds no activity, and [scope] must outlive the page. So a page that keeps
 * this object over a new activity finds the running save and its result.
 */
class PropertySave(private val scope: CoroutineScope, private val store: suspend (PropertyForm) -> Boolean) {
    enum class State { EDITING, SAVING, FAILED, SAVED }

    var state by mutableStateOf(State.EDITING)
        private set

    /** The number of failed saves. A second failure within one frame changes only this value for the page. */
    var failures by mutableIntStateOf(0)
        private set

    /** True while a save runs and after a stored property. */
    val isLocked: Boolean get() = state == State.SAVING || state == State.SAVED

    /** Stores [form] once. Does nothing with an incomplete form, while a save runs, or after a stored property. */
    fun start(form: PropertyForm) {
        if (isLocked || !form.isComplete) return
        state = State.SAVING
        scope.launch { if (store(form)) state = State.SAVED else { failures++; state = State.FAILED } }
    }

    /** Returns [next], the form after an edit of [current]. A locked form keeps its answers. */
    fun edit(current: PropertyForm, next: PropertyForm): PropertyForm = if (isLocked) current else next
}
