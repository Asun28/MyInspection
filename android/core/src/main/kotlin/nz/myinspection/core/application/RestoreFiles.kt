package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.io.InputStream
import nz.myinspection.core.backup.format.BackupFormat
import nz.myinspection.core.media.archive.archivedPhotos

/** What a backup holds, or what the app holds now. [photos] counts files, so two photos that share a file count once. An archived photo does not count, because its file is not on the device. */
data class RestoreNumbers(val properties: Int, val inspections: Int, val photos: Int)

sealed interface CheckedBackup {
    /** The password, each file and the database are good. The unpacked data stays until the next check, [RestoreFiles.clear] or the next start of the app. */
    data class Ready(val madeAtMs: Long, val backup: RestoreNumbers, val live: RestoreNumbers) : CheckedBackup
    /** The archive cannot be used. With [filesStay], something could not be deleted, and files of a backup can still be in the staging folder. */
    data class Refused(val reason: RestoreRefusal, val filesStay: Boolean) : CheckedBackup
    /** The database of the backup cannot be used. [check] is never Complete. [filesStay] as in [Refused]. */
    data class Unusable(val check: DatabaseCheck, val filesStay: Boolean) : CheckedBackup
}

/** One backup between its check and the request of its restore. Blocking: call it off the main thread, and never inside a write or a photo cleanup of the app, because a request waits for both. One call runs at a time, and another one waits for its end.
 *  A [CheckedBackup.Ready] is the present one until the next check or [clear] begins, also if that one fails. */
interface RestoreFiles {
    /** Unpacks and checks [archive], after it deleted what an earlier check left. The live data stays as it is. After an exception, unpacked files can stay until [clear], the next check or the next start of the app.
     *  After the end of a [request] it throws and reads nothing, because the data could take the free space that the next start asks for. */
    fun check(archive: InputStream, passphrase: CharArray): CheckedBackup
    /** Asks for the restore of [checked], the object that [check] gave. NOT_ASKED if it is not the present one. After null, LOW_STORAGE and NOT_ASKED it stays what it was, and the app can ask again.
     *  STANDS, EARLIER_RESTORE and an exception are the end: the caller ends the process, and each later request gives the same at once. See [ApplicationAssembly.requestRestore]. */
    fun request(checked: CheckedBackup.Ready): RestoreRequest?
    /** Deletes the unpacked data. False: files of a backup can still be in the staging folder. */
    fun clear(): Boolean
}

/** The restore files of this assembly. The first check or clear calls [claim] for the staging folder. All calls use that one claim, and it is held until the process ends. [limitMs] is how long a request waits for the writes of the app. */
fun ApplicationAssembly.restoreFiles(swap: RestoreSwap, claim: () -> StagingFolder?, limitMs: Long, usableBytes: () -> Long, syncDirectory: (File) -> Unit, open: (File) -> SqlDriver): RestoreFiles = object : RestoreFiles {
    private val staging by lazy { checkNotNull(claim()) { "another run holds the staging folder" } }

    override fun check(archive: InputStream, passphrase: CharArray): CheckedBackup =
        when (val unpacked = unpackFullBackup(archive, passphrase, staging, usableBytes, syncDirectory)) {
            is Unpacked.Refused -> CheckedBackup.Refused(unpacked.reason, unpacked.filesStay)
            is Unpacked.Ready -> when (val check = checkRestored(unpacked.database, unpacked.media, open)) {
                is DatabaseCheck.Complete -> CheckedBackup.Ready(unpacked.manifest.createdAtMs, check.withPhotos(unpacked.manifest.files.map { it.relPath }), live())
                else -> CheckedBackup.Unusable(check, filesStay = !staging.clear())
            }
        }
    override fun request(checked: CheckedBackup.Ready): RestoreRequest? = null
    override fun clear(): Boolean = false

    private fun live() = database.numbers().withPhotos(database.photoQueries.selectActiveAssetPaths().executeAsList() - database.archivedPhotos().map { it.rel_path }.toSet())
    private fun DatabaseCheck.Complete.withPhotos(paths: List<String>) = RestoreNumbers(properties, inspections, paths.count { it.startsWith(BackupFormat.PHOTOS_AREA) })
}
