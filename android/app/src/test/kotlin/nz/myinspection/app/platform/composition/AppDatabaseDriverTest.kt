package nz.myinspection.app.platform.composition

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.lang.reflect.Proxy
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
}
