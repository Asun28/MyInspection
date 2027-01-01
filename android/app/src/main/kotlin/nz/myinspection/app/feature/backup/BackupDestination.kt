package nz.myinspection.app.feature.backup

import java.net.URLDecoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val STORAGE = "content://com.android.externalstorage.documents/document/"

/** The name that the picker offers for a new backup, with the date and the time of [zone]. It has no character that a USB drive refuses. */
fun backupFileName(ms: Long, zone: ZoneId): String =
    "myinspection-backup-${DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.ROOT).withZone(zone).format(Instant.ofEpochMilli(ms))}.mibk"

/**
 * True only if [address] is known to name one of the two outer folders of the app, or something in it. Android deletes both with the app.
 * False means outside or unknown. Only the storage provider of Android names the place: its document id is a volume, a colon and the path from the root of
 * that volume. The volume "home" is the folder Documents, up to Android 10. Shared storage takes capital and small letters as the same.
 */
fun isInAppFolder(address: String, packageName: String): Boolean {
    if (!address.startsWith(STORAGE)) return false
    val id = try { URLDecoder.decode(address.removePrefix(STORAGE).substringBefore('/'), "UTF-8") } catch (_: IllegalArgumentException) { return false }
    val volume = id.substringBefore(':', "")
    return volume.isNotEmpty() && volume != "home" &&
        Regex("Android/(data|media)/${Regex.escape(packageName)}(/|\\z)", RegexOption.IGNORE_CASE).matchesAt(id, volume.length + 1)
}

/** One tap opens one picker. A second one would answer while the backup of the first one runs. Call it on the main thread. */
class OnePicker {
    /** Runs [launch], unless the answer of an earlier picker is not handled yet. A [launch] that throws opened none. */
    fun open(launch: () -> Unit) { launch() }
    /** The answer started a backup, was refused or was none. */
    fun answered() {}
}

/** Why no backup started in the document that the user just made. */
enum class StartProblem { APP_FOLDER, NO_PASSWORD, BUSY, NO_PICKER }

/** Gives the password of [form] to [start], or says why not. Only a password that [start] got leaves the form. [start] closes it, also when it refuses with false. */
fun startBackup(isInAppFolder: Boolean, form: BackupPasswordForm, start: (RunPassword) -> Boolean): StartProblem? {
    if (isInAppFolder) return StartProblem.APP_FOLDER
    val taken = form.take() ?: return StartProblem.NO_PASSWORD // Android can make the page again while the picker is open, and then the entries are gone.
    return if (start(taken)) null else StartProblem.BUSY
}
