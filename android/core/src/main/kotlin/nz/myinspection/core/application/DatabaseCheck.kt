package nz.myinspection.core.application

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.archive.archivedPhotos

sealed interface DatabaseCheck {
    /** This app can use the database. The numbers count the rows that are not deleted. Rooms, items, photos and notices belong to these rows. */
    data class Complete(val properties: Int, val tenancies: Int, val inspections: Int, val templates: Int) : DatabaseCheck
    /** A newer version of the app wrote the database. */
    data object NewerApp : DatabaseCheck
    /** The file is damaged, its schema is not the schema of this app, or its active rows name other files than the given ones. */
    data object Incomplete : DatabaseCheck
    /** The check could not make or read the new database that it compares with, for example on a full disk. This says nothing about the file. */
    data object NotChecked : DatabaseCheck
}

/** Checks the [database] of a backup against all files in its folder [media]. A restore does this before the user confirms and again in the live place, so [work] takes the temporary database.
 *  Never call it for a database that the app has open, because it deletes the journal beside [database]. */
fun checkRestored(database: File, media: File, open: (File) -> SqlDriver, work: File = database.parentFile): DatabaseCheck {
    val paths = try {
        if (!media.isDirectory) throw IOException("no folder of photos")
        media.walk().onFail { _, failure -> throw failure }.filterNot { it.isDirectory }.map { it.relativeTo(media).invariantSeparatorsPath }.toSet()
    } catch (_: IOException) { return DatabaseCheck.NotChecked } // A folder that cannot be read says nothing about its files.
    return checkDatabase(database, paths, open, work = work)
}

/** Checks the copy [file] of a database against the [assetPaths] beside it. Only the file of an archived photo can be absent. A backup knows the [absent] ones, and the copy must name exactly those. [open] opens a file as the app does: it migrates an older one and throws for a damaged one. */
fun checkDatabase(file: File, assetPaths: Set<String>, open: (File) -> SqlDriver, absent: Set<String>? = null, work: File = file.parentFile): DatabaseCheck {
    var empty: File? = null
    return try {
        val version = RandomAccessFile(file, "r").use { it.seek(USER_VERSION_OFFSET); it.readInt() }
        if (version > MyInspectionDatabase.Schema.version) return DatabaseCheck.NewerApp
        if (version < 1) return DatabaseCheck.Incomplete // The driver would create the schema in it.
        val expected = try {
            empty = File.createTempFile("schema", ".db", work)
            open(empty).use { it.schema() }
        } catch (_: Exception) { return DatabaseCheck.NotChecked } // These two lines do not read the file, so their failure is no sign of damage.
        open(file).use { driver ->
            val db = MyInspectionDatabase(driver)
            val active = db.photoQueries.selectActiveAssetPaths().executeAsList().toSet(); val gone = active - assetPaths
            if (driver.schema() != expected || driver.strings("PRAGMA integrity_check") != listOf("ok") ||
                !active.containsAll(assetPaths) || !db.archivedPhotos().map { it.rel_path }.toSet().containsAll(gone) || absent != null && gone != absent) DatabaseCheck.Incomplete
            else db.numbers()
        }
    } catch (_: Exception) { // Android and the JVM report a damaged file with different exceptions.
        DatabaseCheck.Incomplete
    } finally {
        // The journal mode of the app leaves an empty journal beside each file that it opened.
        if (empty != null) for (path in listOf(empty.path, "${empty.path}-journal", "${file.path}-journal")) File(path).delete()
    }
}

internal fun MyInspectionDatabase.numbers() = DatabaseCheck.Complete(
    propertyQueries.selectActive().executeAsList().size, tenancyQueries.selectActive().executeAsList().size,
    inspectionQueries.selectActive().executeAsList().size, templateVersionQueries.selectActive().executeAsList().size)

private const val USER_VERSION_OFFSET = 60L

/** Each table, index and trigger by type and name, with name, type and NOT NULL of each column. */
private fun SqlDriver.schema(): Map<String, List<String>> = strings("SELECT type || ' ' || name FROM sqlite_master WHERE name NOT GLOB 'sqlite_*'")
    .associateWith { strings("SELECT name || ' ' || type || ' ' || \"notnull\" FROM pragma_table_info('${it.substringAfter(' ')}') ORDER BY name") }

private fun SqlDriver.strings(sql: String): List<String> =
    executeQuery(null, sql, { rows -> QueryResult.Value(buildList { while (rows.next().value) add(rows.getString(0)!!) }) }, 0).value
