package nz.myinspection.core.application

import java.io.*
import java.nio.file.*
import nz.myinspection.core.backup.format.*

/** PASSWORD_NOT_ACCEPTED: the password is wrong, or the head of the file was changed. The two look the same, so a text to the user names both. */
enum class RestoreRefusal { PASSWORD_NOT_ACCEPTED, DAMAGED, NOT_A_FULL_BACKUP, NOT_SUPPORTED, TOO_MANY_FILES, LOW_STORAGE, SOURCE_UNAVAILABLE, WRITE_FAILED }

sealed interface Unpacked {
    class Ready internal constructor(val manifest: BackupManifest, val database: File, val media: File) : Unpacked
    /** With [filesStay], something could not be deleted, and files of the user can still be in the staging folder. */
    data class Refused(val reason: RestoreRefusal, val filesStay: Boolean) : Unpacked
}

/** What the format can hold: a manifest of 64 MiB with entries of 114 bytes, the shortest ones. A lower limit could refuse the only backup of a user. */
const val MAX_RESTORE_FILES = 588_674
/** The free space that a restore leaves (ADR-0006, section 4), and what a file can take on the disk beside its bytes. */
private const val SPARE_BYTES = 512L * 1024 * 1024
private const val BLOCK_BYTES = 4096L
/** The bytes that a restore can take of [usableBytes]. Below zero, it does not begin. */
internal fun roomFor(usableBytes: Long): Long = usableBytes - maxOf(SPARE_BYTES, usableBytes / 10)

/** Checks a full backup and unpacks all its files into [staging], which the caller holds as long as it uses them. It never touches the live data.
 *  [usableBytes] reads the free space of the volume. [syncDirectory] throws an IOException if it fails. Blocking: call it off the main thread. */
fun unpackFullBackup(archive: InputStream, passphrase: CharArray, staging: StagingFolder, usableBytes: () -> Long, syncDirectory: (File) -> Unit, maxFiles: Int = MAX_RESTORE_FILES): Unpacked {
    val database = File(staging.folder, "myinspection.db"); val media = File(staging.folder, "media")
    var stop = RestoreRefusal.WRITE_FAILED
    fun refuseIf(refused: Boolean, reason: RestoreRefusal) { if (refused) { stop = reason; throw IOException("the archive is refused") } }
    fun room() = roomFor(usableBytes())
    val sink = object : BackupSink {
        override fun onManifest(manifest: BackupManifest) {
            refuseIf(manifest.scope != BackupScope.Full, RestoreRefusal.NOT_A_FULL_BACKUP)
            refuseIf(manifest.files.size > maxFiles, RestoreRefusal.TOO_MANY_FILES)
            refuseIf(manifest.files.fold(room()) { left, file -> if (left < file.sizeBytes) -1 else left - file.sizeBytes - BLOCK_BYTES } < 0, RestoreRefusal.LOW_STORAGE)
        }
        override fun openFile(file: BackupFileEntry): OutputStream {
            refuseIf(room() < file.sizeBytes, RestoreRefusal.LOW_STORAGE)
            val target = if (file.relPath == BackupFormat.DB_ENTRY) database else File(media, file.relPath)
            Files.createDirectories(target.parentFile.toPath())
            return Files.newOutputStream(target.toPath(), StandardOpenOption.CREATE_NEW) // Two names can be one file here, for example "a" and "A".
        }
    }
    return try { staging.fill { folder ->
        // The reader wraps each failure of the sink. One that is no IOException goes to the caller, except a name of the archive that this system cannot write.
        val manifest = try { BackupReader.read(archive, passphrase, sink) } catch (failure: BackupSinkException) { throw failure.cause?.takeIf { it !is InvalidPathException } ?: failure }
        Files.createDirectories(media.toPath())
        // The old data is deleted after the restore, so the new bytes are forced to the disk: each file, then its folder.
        folder.walkBottomUp().onFail { _, failure -> throw failure }.forEach { if (it.isDirectory) syncDirectory(it) else FileOutputStream(it, true).use { file -> file.fd.sync() } }
        Unpacked.Ready(manifest, database, media)
    } } catch (failure: IOException) { Unpacked.Refused(when (failure) {
        is WrongPassphraseException -> RestoreRefusal.PASSWORD_NOT_ACCEPTED
        is BackupFormatException -> RestoreRefusal.NOT_SUPPORTED
        is BackupCorruptException -> RestoreRefusal.DAMAGED
        is BackupSourceException -> RestoreRefusal.SOURCE_UNAVAILABLE
        else -> stop
    }, filesStay = !staging.clear()) }
}
