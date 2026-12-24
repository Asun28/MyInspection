package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.File

sealed interface DatabaseCheck {
    /** This app can use the database. The numbers count the rows that are not deleted. Rooms, items, photos and notices belong to these rows. */
    data class Complete(val properties: Int, val tenancies: Int, val inspections: Int, val templates: Int) : DatabaseCheck
    /** A newer version of the app wrote the database. */
    data object NewerApp : DatabaseCheck
    /** The file is damaged, its schema is not the schema of this app, or its active rows name other files than the given ones. */
    data object Incomplete : DatabaseCheck
}

/** Checks the copy [file] of a database against the [assetPaths] beside it. [open] opens a file as the app does: it migrates an older one and throws for a damaged one. */
fun checkDatabase(file: File, assetPaths: Set<String>, open: (File) -> SqlDriver): DatabaseCheck = DatabaseCheck.Complete(0, 0, 0, 0) // RED stub
