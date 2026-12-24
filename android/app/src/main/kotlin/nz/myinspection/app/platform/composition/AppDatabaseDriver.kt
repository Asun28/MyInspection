package nz.myinspection.app.platform.composition

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** The one place that opens the app schema in a database file. docs/DATABASE-DESIGN.md has the reason for the journal mode. */
fun appDatabaseDriver(context: Context, name: String): AndroidSqliteDriver =
    AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name, callback = JournalModeCallback())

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
