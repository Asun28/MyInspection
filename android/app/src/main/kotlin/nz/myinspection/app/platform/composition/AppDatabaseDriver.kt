package nz.myinspection.app.platform.composition

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** The one place that opens the app schema in a database file. docs/DATABASE-DESIGN.md has the reason for the journal mode. */
fun appDatabaseDriver(context: Context, name: String): AndroidSqliteDriver =
    AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name, callback = JournalModeCallback())

/** Sets the rollback journal and the synchronous level before the schema is created or migrated. */
internal class JournalModeCallback : AndroidSqliteDriver.Callback(MyInspectionDatabase.Schema) {
    override fun onConfigure(db: SupportSQLiteDatabase) {
        // Also turns off the write-ahead logging that some Android versions choose by default.
        db.disableWriteAheadLogging()
        // This PRAGMA returns a row, which execSQL refuses.
        db.query("PRAGMA journal_mode=TRUNCATE").use { it.moveToFirst() }
        db.execSQL("PRAGMA synchronous=FULL")
    }
}
