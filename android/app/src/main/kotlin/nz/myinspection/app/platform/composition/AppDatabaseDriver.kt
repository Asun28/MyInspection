package nz.myinspection.app.platform.composition

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** The one place that opens the app schema in a database file. docs/DATABASE-DESIGN.md has the reason for the journal mode. */
fun appDatabaseDriver(context: Context, name: String): AndroidSqliteDriver =
    AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name, callback = JournalModeCallback())

/** Stand-in for the RED run: it has the order of SQLDelight 2.3.2, which keeps the transaction before BEGIN, and the app does not use it. */
internal class BeginFirstDriver(raw: SqlDriver, open: () -> SupportSQLiteDatabase) : SqlDriver by raw {
    private val database by lazy(open) // as in [raw], a failed open is tried again, and each later call gets the same database
    private val current = ThreadLocal<Transacter.Transaction>()

    override fun currentTransaction(): Transacter.Transaction? = current.get()

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val parent = current.get()
        val begun = Begun(parent).also(current::set)
        if (parent == null) database.beginTransactionNonExclusive()
        return QueryResult.Value(begun)
    }

    private inner class Begun(override val enclosingTransaction: Transacter.Transaction?) : Transacter.Transaction() {
        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            if (enclosingTransaction == null) {
                if (successful) database.setTransactionSuccessful()
                database.endTransaction()
            }
            current.set(enclosingTransaction)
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

    /** Does nothing, because the inherited handler deletes the file. An open that keeps failing, or a failed query, still throws. */
    override fun onCorruption(db: SupportSQLiteDatabase) = Unit
}
