package nz.myinspection.app.feature.backup

import android.os.Parcelable
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import java.io.*
import java.util.IdentityHashMap
import kotlin.test.*

class BackupPasswordTest {
    /** Ω, Ж and 漢 stand in no text of Compose, so [shows] also finds a part of the password. */
    private val secret = "ΩЖ漢 "
    private fun shows(text: Any) = secret.trim().any { it in text.toString() }

    private fun form(first: String = secret, second: String = first) = BackupPasswordForm().apply {
        entered.setTextAndPlaceCursorAtEnd(first); repeated.setTextAndPlaceCursorAtEnd(second); revealed = true
    }

    /** The number of texts and character arrays with a part of the password that [root] reaches through fields, those of Compose included. */
    private fun places(root: Any): Int {
        val seen = IdentityHashMap<Any, Unit>(); val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst(); if (seen.put(next, Unit) != null) continue
            if (next is Array<*>) queue.addAll(next.filterNotNull())
            for (type in generateSequence<Class<*>>(next.javaClass) { it.superclass }.takeWhile { !it.name.startsWith("java.") })
                for (field in type.declaredFields.filter { !it.type.isPrimitive })
                    field.apply { isAccessible = true }.get(next)?.let(queue::add)
        }
        return seen.keys.count { it is CharSequence && shows(it) || it is CharArray && shows(String(it)) }
    }

    @Test fun `two equal entries give a password, and without them the entries stay`() {
        val refused = listOf("" to "", "" to secret).map { it to PasswordProblem.EMPTY } +
            listOf(secret to "", secret to secret.lowercase(), secret to secret.trim()).map { it to PasswordProblem.DIFFERENT }
        for ((entries, why) in refused) {
            val (first, second) = entries
            form(first, second).run { assertEquals(listOf(why, null, first, second), listOf(problem, take(), "${entered.text}", "${repeated.text}")) }
        }
        for (good in listOf(secret, "  ")) assertEquals(null to good, form(good).run { problem to take()!!.use { String(it.characters) } })
    }

    @Test fun `Back asks while one entry is not empty`() {
        assertEquals(listOf(false, true, true, true), listOf(form(""), form(secret, ""), form("", secret), form()).map { it.asksBeforeExit })
        for (empty in listOf<(BackupPasswordForm) -> Unit>({ it.take()!!.close() }, { it.clear() })) assertFalse(form().also(empty).asksBeforeExit)
    }

    @Test fun `after a run took the password, and after a cancel, no object behind the form holds it`() {
        for (empty in listOf<(BackupPasswordForm) -> Unit>({ it.take()!!.close() }, { it.clear() })) {
            val form = form()
            assertTrue(places(form.entered) > 0 && places(form.repeated) > 0 && form.revealed)
            empty(form)
            assertEquals(listOf(0, PasswordProblem.EMPTY, false), listOf(places(form), form.problem, form.revealed))
        }
    }

    @Test fun `the characters are overwritten after a result and after an error, and there is no second run`() {
        for (failure in listOf(null, IOException("full"))) {
            val run = form().take()!!; var held = CharArray(0)
            val result = runCatching { run.use { held = it.characters; assertEquals(secret, String(held)); failure?.let { throw it } } }
            assertEquals(failure to "\u0000".repeat(secret.length), result.exceptionOrNull() to String(held))
            assertFailsWith<IllegalStateException> { run.characters }
        }
    }

    @Test fun `no print, no text form and no saved state holds the password`() {
        val (out, err) = System.out to System.err; val printed = ByteArrayOutputStream(); PrintStream(printed).let { System.setOut(it); System.setErr(it) }
        try { form().take()!!.use { it.characters } } finally { System.setOut(out); System.setErr(err) }
        assertEquals("", "$printed")
        form().take()!!.use { run -> for (holder in listOf(form(), run)) assertFalse(shows(holder) || holder is Serializable || holder is Parcelable) }
    }
}
