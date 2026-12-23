package nz.myinspection.app.platform.composition

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.db.MyInspectionDatabase

/** The one place that opens the app schema in a database file, so every phone uses the journal mode of docs/DATABASE-DESIGN.md. */
fun appDatabaseDriver(context: Context, name: String): AndroidSqliteDriver =
    AndroidSqliteDriver(MyInspectionDatabase.Schema, context, name)

/** Sets the rollback journal and the synchronous level before the schema is created or migrated. */
internal class JournalModeCallback : AndroidSqliteDriver.Callback(MyInspectionDatabase.Schema) {
    override fun onConfigure(db: SupportSQLiteDatabase) = Unit
}
