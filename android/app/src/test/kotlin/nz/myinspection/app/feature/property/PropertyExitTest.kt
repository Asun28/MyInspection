package nz.myinspection.app.feature.property

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import nz.myinspection.core.application.PropertyKind

/** Cancel and system Back on the Add property page. */
class PropertyExitTest {
    private fun saveWith(answer: CompletableDeferred<Boolean>) = PropertySave(CoroutineScope(Dispatchers.Unconfined)) { answer.await() }

    @Test
    fun `an empty form closes, and each single answer asks first, also after a refused save`() {
        val save = saveWith(CompletableDeferred())
        for (isRefused in listOf(false, true)) {
            assertEquals(PropertyExit.CLOSE, save.exitOf(PropertyForm(areErrorsShown = isRefused)))
            for (form in listOf(PropertyForm("1"), PropertyForm(kind = PropertyKind.RENTAL), PropertyForm(isBoardingHouse = false)))
                assertEquals(PropertyExit.ASK, save.exitOf(form.copy(areErrorsShown = isRefused)))
        }
    }

    @Test
    fun `a running save and a stored property stay, and a failed save asks again`() {
        val form = PropertyForm("1 Rimu Road", PropertyKind.RENTAL, isBoardingHouse = false)
        for ((isStored, exit) in listOf(true to PropertyExit.STAY, false to PropertyExit.ASK)) {
            val answer = CompletableDeferred<Boolean>()
            val save = saveWith(answer).apply { start(form) }
            assertEquals(PropertyExit.STAY, save.exitOf(form))
            answer.complete(isStored)
            assertEquals(exit, save.exitOf(form))
        }
    }
}
