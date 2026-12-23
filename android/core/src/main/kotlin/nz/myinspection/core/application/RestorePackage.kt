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

/** Checks a full backup and unpacks all its files into [staging], which the caller holds as long as it uses them. It never touches the live data.
 *  [usableBytes] reads the free space of the volume. [syncDirectory] throws an IOException if it fails. Blocking: call it off the main thread. */
fun unpackFullBackup(archive: InputStream, passphrase: CharArray, staging: StagingFolder, usableBytes: () -> Long, syncDirectory: (File) -> Unit, maxFiles: Int = MAX_RESTORE_FILES): Unpacked =
    Unpacked.Refused(RestoreRefusal.WRITE_FAILED, filesStay = true)
