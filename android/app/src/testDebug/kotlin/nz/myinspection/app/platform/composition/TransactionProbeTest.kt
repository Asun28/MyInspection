package nz.myinspection.app.platform.composition

import kotlin.test.Test
import kotlin.test.assertEquals

class TransactionProbeTest {
    private val x = ProbeStep("REJECTED", 1, listOf("rollback"), false)
    private val y = x.copy(end = "SENTINEL")
    private val z = ProbeStep("DONE", 1, listOf("commit"), false)
    private val begin = ProbeStep("SQLiteDatabaseLockedException", 0, emptyList(), false)
    private val clean = TransactionTrace(begin, x, y, z, 1, listOf("B", "Z"))

    @Test
    fun `only the trace without a fault is clean`() {
        fun each(change: ProbeStep.() -> ProbeStep) = listOf(clean.copy(begin = begin.change()), clean.copy(x = x.change()), clean.copy(y = y.change()), clean.copy(z = z.change()))
        val faults = each { copy(current = true) } + each { copy(hooks = hooks + "rollback") }.drop(1) + each { copy(hooks = emptyList()) }.drop(1) + // begin has no hook
            listOf(listOf("B", "X", "Z"), listOf("B", "Y", "Z"), listOf("B")).map { clean.copy(rows = it) } + listOf(0, 2).map { clean.copy(notices = it) } +
            clean.copy(x = x.copy(end = "RollbackException")) + clean.copy(y = y.copy(end = "RollbackException")) + clean.copy(z = z.copy("IllegalStateException", 0))
        assertEquals("CLEAN", clean.result())
        assertEquals(emptyList(), faults.filter { it.result() != "DIRTY" })
    }

    @Test
    fun `a trace without the lock, the row of B or an insert of X or Y is incomplete, clean or not`() {
        val missing = listOf(clean, clean.copy(z = z.copy(current = true))).flatMap { listOf(it.copy(begin = begin.copy(end = "ENTERED")), it.copy(begin = begin.copy(end = "SQLiteException")),
            it.copy(begin = begin.copy(inserts = 1)), it.copy(begin = begin.copy(hooks = listOf("rollback"))), it.copy(rows = listOf("Z")), it.copy(x = x.copy(inserts = 0)), it.copy(y = y.copy(inserts = 0))) }
        assertEquals(emptyList(), missing.filter { it.result() != "INCOMPLETE" })
    }
}
