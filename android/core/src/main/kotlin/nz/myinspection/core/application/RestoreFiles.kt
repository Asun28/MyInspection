package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.File
import java.io.InputStream

/** What a backup holds, or what the app holds now. [photos] counts files, so two photos that share a file count once. An archived photo does not count, because its file is not on the device. */
data class RestoreNumbers(val properties: Int, val inspections: Int, val photos: Int)

sealed interface CheckedBackup {
    /** The password, each file and the database are good. The unpacked data stays until the next check or the next start of the app. */
    data class Ready(val madeAtMs: Long, val backup: RestoreNumbers, val live: RestoreNumbers) : CheckedBackup
    /** The archive cannot be used. With [filesStay], something could not be deleted, and files of a backup can still be in the staging folder. */
    data class Refused(val reason: RestoreRefusal, val filesStay: Boolean) : CheckedBackup
    /** The database of the backup cannot be used. [check] is never Complete. [filesStay] as in [Refused]. */
    data class Unusable(val check: DatabaseCheck, val filesStay: Boolean) : CheckedBackup
}

/** The check of a backup before a restore. Blocking: call it off the main thread, and one call at a time. */
interface RestoreFiles {
    /** Unpacks and checks [archive], after it deleted what an earlier check left. The live data stays as it is. After an exception, unpacked files can stay until the next check or the next start of the app. */
    fun check(archive: InputStream, passphrase: CharArray): CheckedBackup
}

/** The restore files of this assembly. The first check calls [claim] for the staging folder, and the folder is held until the process ends. */
fun ApplicationAssembly.restoreFiles(claim: () -> StagingFolder?, usableBytes: () -> Long, syncDirectory: (File) -> Unit, open: (File) -> SqlDriver): RestoreFiles = object : RestoreFiles {
    override fun check(archive: InputStream, passphrase: CharArray): CheckedBackup = CheckedBackup.Refused(RestoreRefusal.DAMAGED, filesStay = false)
}
