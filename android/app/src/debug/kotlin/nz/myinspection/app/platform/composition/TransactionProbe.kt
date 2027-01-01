package nz.myinspection.app.platform.composition

import android.app.Activity
import android.util.Log
import app.cash.sqldelight.Query
import app.cash.sqldelight.TransactionWithReturn
import app.cash.sqldelight.db.SqlDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** One outer transaction: how its call ended, how many of its inserts returned, which hooks ran, and if its driver had a current transaction after it. */
internal data class ProbeStep(val end: String, val inserts: Int, val hooks: List<String>, val current: Boolean)

/** One run of the probe. [notices] counts the query notifications of X, Y and Z. [rows] are the ids that a new driver reads after A and B are closed. */
internal data class TransactionTrace(val begin: ProbeStep, val x: ProbeStep, val y: ProbeStep, val z: ProbeStep, val notices: Int, val rows: List<String>) {
    fun result(): String {
        val complete = begin.end == LOCKED && begin.inserts == 0 && begin.hooks.isEmpty() && "B" in rows && x.inserts == 1 && y.inserts == 1
        return if (!complete) "INCOMPLETE" else if (this == CLEAN) "CLEAN" else "DIRTY"
    }

    private companion object {
        const val LOCKED = "SQLiteDatabaseLockedException"
        val CLEAN = TransactionTrace(ProbeStep(LOCKED, 0, emptyList(), false), ProbeStep("REJECTED", 1, listOf("rollback"), false),
            ProbeStep("SENTINEL", 1, listOf("rollback"), false), ProbeStep("DONE", 1, listOf("commit"), false), 1, listOf("B", "Z"))
    }
}

private object Sentinel : Throwable()

/** Runs every step on the calling thread. The first transaction of A runs inside the transaction of B, so B holds the lock until A is back, and the probe itself never waits. */
internal fun transactionTrace(open: () -> SqlDriver): TransactionTrace {
    var notices = 0
    val trace = open().use { a ->
        open().use { b ->
            a.ids(); b.ids() // a driver opens its file at the first use
            val begin = MyInspectionDatabase(b).transactionWithResult { b.insert("B"); a.step("A") { "ENTERED" } }
            MyInspectionDatabase(a).propertyQueries.selectActive().addListener(Query.Listener { notices++ })
            TransactionTrace(begin, a.step("X") { rollback("REJECTED") }, a.step("Y") { throw Sentinel }, a.step("Z", noEnclosing = true) { "DONE" }, notices, emptyList())
        }
    }
    return trace.copy(rows = open().use { it.ids() })
}

private fun SqlDriver.ids() = MyInspectionDatabase(this).propertyQueries.selectActive().executeAsList().map { it.id }.sorted()

private fun SqlDriver.insert(id: String) = MyInspectionDatabase(this).propertyQueries.insert(id, "$id Example Probe Road", "RENTAL", 0, 1, 1)

private fun SqlDriver.step(id: String, noEnclosing: Boolean = false, end: TransactionWithReturn<String>.() -> String): ProbeStep {
    var inserts = 0; val hooks = mutableListOf<String>()
    val ended = try {
        MyInspectionDatabase(this).transactionWithResult(noEnclosing) {
            afterCommit { hooks += "commit" }; afterRollback { hooks += "rollback" }
            insert(id); inserts++
            end()
        }
    } catch (thrown: Throwable) { if (thrown === Sentinel) "SENTINEL" else thrown.javaClass.simpleName }
    return ProbeStep(ended, inserts, hooks, currentTransaction() != null)
}

/** One run on a database of its own, which it deletes, with one TRANSACTION-PROBE line in the log. */
internal fun Activity.startTransactionProbe() = Thread {
    val name = "probe-transaction.db"
    deleteDatabase(name)
    val line = try { transactionTrace { appDatabaseDriver(applicationContext, name) }.let { "${it.result()} $it" } } catch (failure: Throwable) { "INCOMPLETE error=${failure.javaClass.name}" }
    deleteDatabase(name)
    val left = databaseList().filter { it.startsWith(name) }
    Log.i("TRANSACTION-PROBE", if (left.isEmpty()) line else "INCOMPLETE left=$left was $line")
    runOnUiThread(::finish)
}.start()
