package nz.myinspection.app.platform.composition

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** The one place that opens the app schema in a database file. docs/DATABASE-DESIGN.md has the reason for the journal mode. */
fun appDatabaseDriver(context: Context, name: String): SqlDriver {
    val callback = JournalModeCallback()
    val raw = AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name, callback = callback)
    return BeginFirstDriver(raw) { raw.executeQuery(null, "SELECT 1", { QueryResult.Unit }, 0); callback.opened } // the query only opens the file
}

/**
 * Runs SQL with [raw], and begins and ends each transaction itself on the database of [open], which must be the one of [raw].
 * [raw] of SQLDelight 2.3.2 keeps a new transaction for the thread before BEGIN. When BEGIN fails, that entry stays, and later
 * writes of the thread run without a transaction. Remove this class with the first stable release that has sqldelight pull request 6406.
 */
internal class BeginFirstDriver(raw: SqlDriver, open: () -> SupportSQLiteDatabase) : SqlDriver by raw {
    private val database by lazy(open) // as in [raw], a failed open is tried again, and each later call gets the same database
    private val current = ThreadLocal<Transacter.Transaction>()

    override fun currentTransaction(): Transacter.Transaction? = current.get()

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val parent = current.get()
        if (parent == null) database.beginTransactionNonExclusive()
        return QueryResult.Value(Begun(parent).also(current::set))
    }

    private inner class Begun(override val enclosingTransaction: Transacter.Transaction?) : Transacter.Transaction() {
        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            try {
                // [use] ends once, also after an error of the mark, and adds an error of the end to that one as suppressed.
                if (enclosingTransaction == null) AutoCloseable(database::endTransaction).use { if (successful) database.setTransactionSuccessful() }
            } finally {
                current.set(enclosingTransaction)
            }
            return QueryResult.Unit
        }
    }
}

/** Runs [use] with [open]. When [use] throws, closes the driver that it opened, so a later attempt leaves no second one open. */
internal fun <T> closingOnFailure(open: () -> SqlDriver, use: (() -> SqlDriver) -> T): T {
    var driver: SqlDriver? = null
    try {
        return use { open().also { driver = it } }
    } catch (failure: Throwable) {
        try { driver?.close() } catch (second: Throwable) { failure.addSuppressed(second) }
        throw failure
    }
}

/** Sets the rollback journal and the synchronous level before the schema is created or migrated, and keeps a damaged file. */
internal class JournalModeCallback : AndroidSqliteDriver.Callback(MyInspectionDatabase.Schema) {
    override fun onConfigure(db: SupportSQLiteDatabase) {
        // Also turns off the write-ahead logging that some Android versions choose by default.
        db.disableWriteAheadLogging()
        // This PRAGMA returns a row, which execSQL refuses.
        db.query("PRAGMA journal_mode=TRUNCATE").use { it.moveToFirst() }
        db.execSQL("PRAGMA synchronous=FULL")
    }

    /** The database of the last open that succeeded, which is the one that the driver works on. */
    lateinit var opened: SupportSQLiteDatabase
        private set

    override fun onOpen(db: SupportSQLiteDatabase) { opened = db }

    /** Does nothing, because the inherited handler deletes the file. An open that keeps failing, or a failed query, still throws. */
    override fun onCorruption(db: SupportSQLiteDatabase) = Unit
}
