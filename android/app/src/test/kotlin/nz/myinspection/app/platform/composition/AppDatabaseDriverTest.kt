package nz.myinspection.app.platform.composition

import android.content.ContextWrapper
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.TransactionWithReturn
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.lang.reflect.Proxy
import kotlin.concurrent.thread
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.fail

class AppDatabaseDriverTest {
    private val calls = mutableListOf<String>()

    /** TestNG runs every test of this class on one instance. */
    @BeforeTest
    fun clearCalls() = calls.clear()

    /** An interface that records each call and answers with [result], or with [text] where the method returns a String. */
    private inline fun <reified T> recording(result: Any?, text: String? = null): T =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(T::class.java)) { _, method, args ->
            calls += listOf(method.name).plus(args.orEmpty()).joinToString(" ")
            (if (method.returnType == String::class.java) text else result).takeIf { method.returnType != Void.TYPE }
        } as T

    @Test
    fun `configure turns write-ahead logging off, sets the TRUNCATE journal, then synchronous FULL`() {
        JournalModeCallback().onConfigure(recording<SupportSQLiteDatabase>(result = recording<Cursor>(result = true)))
        assertEquals(listOf("disableWriteAheadLogging", "query PRAGMA journal_mode=TRUNCATE", "moveToFirst", "close",
            "execSQL PRAGMA synchronous=FULL"), calls)
    }

    @Test
    fun `a corruption report changes no byte of the database file and calls nothing on the database, open or closed`() {
        val file = File.createTempFile("damaged", ".db")
        try {
            val bytes = ByteArray(64) { it.toByte() }.also(file::writeBytes)
            val callback = JournalModeCallback()
            for (isOpen in listOf(true, false)) {
                val report = runCatching { callback.onCorruption(recording(result = isOpen, text = file.path)) }
                assertContentEquals(bytes, file.takeIf { it.exists() }?.readBytes(), "isOpen=$isOpen")
                assertEquals(emptyList<String>(), calls, "isOpen=$isOpen")
                assertNull(report.exceptionOrNull(), "isOpen=$isOpen")
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun `a failed composition closes the driver that it opened once and keeps its error, and closes nothing when it opened none`() {
        val failure = AssertionError()
        assertSame(failure, assertFailsWith<AssertionError> {
            closingOnFailure({ recording<SqlDriver>(result = Unit) }) { open -> open(); throw failure }
        })
        assertEquals(listOf("close"), calls)
        assertSame(failure, assertFailsWith<AssertionError> { closingOnFailure({ fail("opened") }) { throw failure } })
    }

    @Test
    fun `an exception or an Error of the close is suppressed in the first error`() {
        for (second in listOf(IllegalStateException(), AssertionError())) {
            val first = IllegalStateException()
            val broken = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SqlDriver::class.java)) { _, _, _ -> throw second } as SqlDriver
            assertSame(first, assertFailsWith<IllegalStateException> { closingOnFailure({ broken }) { open -> open(); throw first } })
            assertSame(second, first.suppressed.singleOrNull())
        }
    }

    @Test
    fun `a composition that succeeds keeps its driver open`() {
        val driver = recording<SqlDriver>(result = Unit)
        assertSame(driver, closingOnFailure({ driver }) { open -> open() })
        assertEquals(emptyList<String>(), calls)
    }

    private class Tables(driver: SqlDriver) : TransacterImpl(driver) { fun changed() = notifyQueries(1) { emit -> emit("photo") } }

    /** The driver under test over a raw driver and a database that record the names of their calls. A call with an entry in [errors] throws it, and a call that no double expects fails on the absent object. */
    private fun guard(errors: Map<String, Throwable> = emptyMap()): SqlDriver {
        fun step(name: String) { calls += name; errors[name]?.let { throw it } }
        @Suppress("UNCHECKED_CAST") fun <T> absent(): T = null as T
        return BeginFirstDriver(object : SqlDriver by absent() { override fun notifyListeners(vararg queryKeys: String) = step("notifyListeners") }) { step("open"); object : SupportSQLiteDatabase by absent() {
            override fun beginTransactionNonExclusive() = step(BEGIN)
            override fun setTransactionSuccessful() = step(MARK)
            override fun endTransaction() = step(END)
        } }
    }

    /** Runs a transaction in which each call of [steps] throws, with the calls [expected], and then a whole one on the same thread. */
    private fun failing(steps: List<String>, expected: List<String>) {
        val errors = steps.associateWithTo(mutableMapOf<String, Throwable>()) { IllegalStateException(it) }; val thrown = errors.values.toList(); val guard = guard(errors); calls.clear()
        val error = assertFailsWith<IllegalStateException> { Tables(guard).transaction { afterCommit { calls += "committed" }; calls += "body" } }
        assertSame(thrown[0], error); assertEquals(thrown.drop(1), error.suppressed.toList()); assertEquals(expected, calls); assertNull(guard.currentTransaction(), "$steps")
        errors.clear(); calls.clear(); Tables(guard).transaction { calls += "body" }
        assertEquals(listOfNotNull("open".takeIf { it in steps }, BEGIN, "body", MARK, END), calls)
    }

    @Test
    fun `a failed open or BEGIN throws its own error without a body or an END, and the next transaction of the thread is a whole one`() {
        failing(listOf("open"), listOf("open")); failing(listOf(BEGIN), listOf("open", BEGIN))
        val failure = IllegalStateException(); val driver = appDatabaseDriver(object : ContextWrapper(null) { override fun getCacheDir() = throw failure }, "app.db") // androidx asks for this folder when it opens the file
        assertSame(failure, assertFailsWith<IllegalStateException> { Tables(driver).transaction { fail("body") } }); assertNull(driver.currentTransaction())
    }

    @Test
    fun `each outer transaction has one BEGIN and one END, its result, its hooks and its notice, and a child gives the thread back to its parent`() {
        val guard = guard(); val tables = Tables(guard); val thrown = AssertionError()
        fun run(expected: List<String>, body: TransactionWithReturn<String?>.() -> String?): String? {
            calls.clear()
            val result = try { tables.transactionWithResult<String?> {
                val root = assertNotNull(guard.currentTransaction())
                afterCommit { calls += "committed" }; afterRollback { calls += "rolled back" }; tables.changed()
                body().also { assertSame(root, guard.currentTransaction()) }
            } } catch (same: AssertionError) { assertSame(thrown, same); null }
            assertEquals(expected, calls); assertNull(guard.currentTransaction())
            return result
        }
        val commit = listOf(MARK, END, "notifyListeners", "committed"); val undo = listOf(BEGIN, END, "rolled back")
        assertEquals("DONE", run(listOf("open", BEGIN) + commit) { "DONE" })
        assertEquals("REJECTED", run(undo) { rollback("REJECTED") })
        assertNull(run(undo) { throw thrown })
        assertEquals("DONE", run(listOf(BEGIN) + commit) { tables.transactionWithResult { "DONE" } })
        assertEquals("DONE", run(undo) { runCatching { tables.transaction { rollback() } }; "DONE" })
        assertEquals("DONE", run(listOf(BEGIN, BEGIN, MARK, END) + commit) { thread { tables.transaction { } }.join(); "DONE" })
    }

    @Test
    fun `an END runs once, its error never replaces the error of the success mark, and the thread has no transaction after it`() {
        for (steps in listOf(listOf(MARK), listOf(END), listOf(MARK, END))) failing(steps, listOf("open", BEGIN, "body", MARK, END))
    }

    private companion object { const val BEGIN = "beginTransactionNonExclusive"; const val MARK = "setTransactionSuccessful"; const val END = "endTransaction" }
}
