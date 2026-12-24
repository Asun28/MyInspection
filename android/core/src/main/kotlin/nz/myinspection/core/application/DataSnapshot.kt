package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.*
import nz.myinspection.core.backup.format.*
import nz.myinspection.core.media.*
import nz.myinspection.core.media.archive.MediaArchiveLedger

/** The data of the app on disk. A backup holds [staging] as its StagingFolder. [open] opens a database file as the app does, and it throws for a damaged one. */
class AppDataFiles(val database: File, val mediaRoot: File, val staging: File, val open: (File) -> SqlDriver)

sealed interface DataSnapshot {
    /** The caller deletes the staging folder after it read the [sources]. [inspections] counts the inspections in the copy that are not deleted, drafts included. */
    class Ready internal constructor(internal val sources: List<BackupSourceFile>, val inspections: Int) : DataSnapshot
    sealed interface Problem : DataSnapshot
    /** Active rows name these files and they are not in the media folder. */
    data class MissingFiles(val relPaths: List<String>) : Problem
    /** The app could not write or read a file of the snapshot, for example on a full disk. This does not say that the database is damaged. */
    data object Failed : Problem
    /** The check did not find a complete database of this app in the copy, or the copy holds other numbers than the live one. */
    data object DamagedDatabase : Problem
}

/** The files of a full backup: the database at one moment and each file that an active row of that moment names. A photo without its file stays out if it is archived and an older verified backup holds it. The copy of the database goes into [folder]. */
internal fun ApplicationAssembly.takeSnapshot(files: AppDataFiles, folder: File = files.staging): DataSnapshot = try {
    val copy = File(folder, "snapshot.db")
    val (paths, archived, numbers) = copyDatabase(files.database, copy) ?: return DataSnapshot.DamagedDatabase
    val (stored, absent) = paths.partition { NoFollowLeafDeletion.isSafe(files.mediaRoot, it) && File(files.mediaRoot, it).isFile }
    val missing = absent - archived
    if (missing.isNotEmpty()) DataSnapshot.MissingFiles(missing)
    else when (checkDatabase(copy, stored.toSet(), files.open, absent.toSet())) {
        numbers -> DataSnapshot.Ready(listOf(source(BackupFormat.DB_ENTRY, copy)) + stored.map { source(it, File(files.mediaRoot, it)) }, numbers.inspections)
        DatabaseCheck.NotChecked -> DataSnapshot.Failed
        else -> DataSnapshot.DamagedDatabase
    }
} catch (_: IOException) { DataSnapshot.Failed }

/** Copies the database file and reads the asset paths and the numbers in one transaction that changes nothing. The app has one connection, so no
 *  write runs beside the copy, and with a rollback journal the file holds every commit. A database in write-ahead mode stops the copy.
 *  Null: the live database cannot be read, for example because it lacks a table. */
private fun ApplicationAssembly.copyDatabase(live: File, copy: File): Triple<List<String>, Set<String>, DatabaseCheck.Complete>? {
    var outermost = false // afterCommit runs at once only in an outermost transaction; noEnclosing would leave its own one in the caller's
    database.transaction { afterCommit { outermost = true } }
    check(outermost) { "a snapshot refuses an enclosing transaction" }
    return database.transactionWithResult {
        val read = try { Triple(database.photoQueries.selectActiveAssetPaths().executeAsList(), MediaArchiveLedger(database, clock, ids).archivedPhotosWithValidReceipt(), database.numbers()) }
            catch (_: Exception) { return@transactionWithResult null } // Android and the JVM report a damaged database with different exceptions.
        live.copyTo(copy, overwrite = true)
        // Bytes 18 and 19 of the file are 1 with a rollback journal, and 2 with a write-ahead log, which can hold commits beside the file.
        if (RandomAccessFile(copy, "r").use { it.seek(18); it.readShort().toInt() } != 0x0101) throw IOException("no rollback journal")
        read
    }
}

/** Hashes the stored file, because photo.content_hash of an imported photo is the hash of its source file. The owner is the property of the path. */
private fun source(relPath: String, file: File): BackupSourceFile {
    val digest = file.inputStream().use(StreamDigests::digest)
    return BackupSourceFile(BackupFileEntry(relPath, digest.sizeBytes, digest.sha256), relPath.split('/').getOrNull(1)) { file.inputStream() }
}
