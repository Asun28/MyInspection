package nz.myinspection.app.platform.composition

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals

class AppDatabaseDriverTest {
    private val calls = mutableListOf<String>()

    /** An interface that records each call and answers with [result]. */
    private inline fun <reified T> recording(result: Any?): T =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(T::class.java)) { _, method, args ->
            calls += listOf(method.name).plus(args.orEmpty()).joinToString(" ")
            result.takeIf { method.returnType != Void.TYPE }
        } as T

    @Test
    fun `configure turns write-ahead logging off, sets the TRUNCATE journal, then synchronous FULL`() {
        JournalModeCallback().onConfigure(recording<SupportSQLiteDatabase>(result = recording<Cursor>(result = true)))
        assertEquals(listOf("disableWriteAheadLogging", "query PRAGMA journal_mode=TRUNCATE", "moveToFirst", "close",
            "execSQL PRAGMA synchronous=FULL"), calls)
    }
}
