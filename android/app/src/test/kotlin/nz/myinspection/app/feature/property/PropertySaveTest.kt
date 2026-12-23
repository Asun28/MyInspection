package nz.myinspection.app.feature.property

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import nz.myinspection.app.feature.property.PropertySave.State.EDITING
import nz.myinspection.app.feature.property.PropertySave.State.FAILED
import nz.myinspection.app.feature.property.PropertySave.State.SAVED
import nz.myinspection.app.feature.property.PropertySave.State.SAVING
import nz.myinspection.core.application.PropertyKind

/** The save of the Add property page, with a store that answers when the test says so. */
class PropertySaveTest {
    private val form = PropertyForm("1 Rimu Road", PropertyKind.RENTAL, isBoardingHouse = false)
    private val changed = form.copy(address = "2 Kauri Street")

    private class Run {
        val stored = mutableListOf<PropertyForm>()
        val answers = List(3) { CompletableDeferred<Boolean>() }
        val save = PropertySave(CoroutineScope(Dispatchers.Unconfined)) { stored += it; answers[stored.size - 1].await() }
    }

    @Test
    fun `a running save and a stored property let no second save start`() = with(Run()) {
        save.start(form)
        save.start(changed)
        assertEquals(SAVING, save.state)
        answers[0].complete(true)
        assertEquals(SAVED, save.state)
        save.start(changed)
        assertEquals(listOf(form), stored)
    }

    @Test
    fun `each failed save is counted and can run again with a changed form`() = with(Run()) {
        for (i in 0..1) {
            save.start(form)
            assertEquals(SAVING, save.state)
            answers[i].complete(false)
            assertEquals(FAILED, save.state)
            assertEquals(i + 1, save.failures)
        }
        save.start(changed)
        answers[2].complete(true)
        assertEquals(SAVED, save.state)
        assertEquals(listOf(form, form, changed), stored)
    }

    @Test
    fun `an incomplete form stores nothing and keeps the state`() = with(Run()) {
        save.start(form.copy(kind = null))
        assertEquals(EDITING, save.state)
        assertEquals(emptyList(), stored)
    }

    @Test
    fun `an edit counts before a save and after a failed one, and not from the start of a save to the stored property`() {
        val failed = Run().apply { save.start(form); answers[0].complete(false) }
        assertEquals(changed, Run().save.edit(form, changed))
        assertEquals(changed, failed.save.edit(form, changed))
        val run = Run().apply { save.start(form) }
        assertEquals(form, run.save.edit(form, changed))
        run.answers[0].complete(true)
        assertEquals(form, run.save.edit(form, changed))
    }
}
