package nz.myinspection.app.feature.backup

import kotlin.test.*

class OneRunTest {
    private fun password() = RunPassword("pass".toCharArray())
    private fun isClosed(password: RunPassword) = runCatching { password.characters }.isFailure

    @Test fun `a run has the one array of its password, and ends after the array is overwritten and the process is let go`() {
        val events = mutableListOf<String>(); val password = password(); val held = password.characters
        lateinit var one: OneRun
        fun next() = one.start(password(), {}, {}, {})
        one = OneRun({ events += "work"; it() }, { events += "keep"; it(); events += "let go ${isClosed(password)} ${next()}" })
        assertTrue(one.start(password, { events += "begin" }, { assertSame(held, it.characters); events += "body"; 7 },
            { events += "end ${it.getOrNull()} ${held.all { c -> c == '\u0000' }} ${next()}" }))
        assertEquals(listOf("begin", "work", "keep", "body", "let go false false", "end 7 true false"), events)
        assertTrue(next(), "after the end")
    }

    @Test fun `a start beside a run closes its own password and not the one of the run`() {
        lateinit var held: () -> Unit; val first = password(); val second = password(); var calls = 0
        val one = OneRun({ held = it }, { it() })
        assertTrue(one.start(first, {}, {}, {}))
        for (password in listOf(second, first)) assertFalse(one.start(password, { calls++ }, { calls++ }, { calls++ }))
        assertEquals(listOf(true, false, 0), listOf(isClosed(second), isClosed(first), calls))
        held()
        assertTrue(isClosed(first))
    }

    @Test fun `a run that fails at any point closes its password, ends once and lets a new one start`() {
        val fail = { throw OutOfMemoryError("full") }; val run = { block: () -> Unit -> block() }
        val cases = listOf<Triple<OneRun, () -> Unit, () -> Int>>(Triple(OneRun(run, run), fail, { 7 }), Triple(OneRun({ fail() }, run), {}, { 7 }),
            Triple(OneRun({ it(); fail() }, run), {}, { 7 }), Triple(OneRun(run, { fail() }), {}, { 7 }), Triple(OneRun(run, run), {}, fail), Triple(OneRun(run, { it(); fail() }), {}, { 7 }))
        val ends = cases.map { (one, begin, body) ->
            val password = password(); val ends = mutableListOf<Any?>()
            assertTrue(one.start(password, begin, { body() }) { ends += it.getOrElse { thrown -> thrown.message } })
            assertTrue(isClosed(password)); assertTrue(one.start(password(), {}, {}, {}))
            ends
        }
        assertEquals(listOf<List<Any?>>(listOf("full"), listOf("full"), listOf(7), listOf("The body did not run."), listOf("full"), listOf(7)), ends)
    }

    @Test fun `a block that runs late, or after its work failed, ends the run once`() {
        for (failure in listOf(null, OutOfMemoryError("full"))) {
            var held = {}; val password = password(); val ends = mutableListOf<Any?>()
            val one = OneRun({ held = it; failure?.let { thrown -> throw thrown } }, { it() })
            assertTrue(one.start(password, {}, { error("body") }, { ends += it.exceptionOrNull()?.message }))
            assertEquals(failure != null, isClosed(password))
            held(); held()
            assertEquals(listOf<Any?>(failure?.message ?: "body"), ends); assertTrue(isClosed(password))
        }
    }
}
