package nz.myinspection.app.feature.backup

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import nz.myinspection.app.feature.schedule.SchedulePresentation
import nz.myinspection.core.application.BackupStatus
import nz.myinspection.core.application.VerifiedBackup

/** The last verified backup, as the page Backup reads it. */
sealed interface LastBackup {
    /** The read failed. It is not an answer that no backup exists. */
    data object Failed : LastBackup
    /** [details] is null if they are not on this device, for example after a restore. */
    data class Loaded(val verified: VerifiedBackup?, val details: BackupDetails?) : LastBackup
}

/** Blocking: call it off the main thread. */
fun readLastBackup(status: BackupStatus, details: BackupDetailsStore): LastBackup = try {
    val verified = status.lastVerified()
    LastBackup.Loaded(verified, verified?.let { details.read(it.receiptId) })
} catch (_: Exception) {
    LastBackup.Failed
}

/** The lines of the two permanent rows of the page Backup (context/DESIGN.md, Backup setup and health). No row takes a value from the other. */
class BackupHealth(private val zone: ZoneId) {
    private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun lastVerified(last: LastBackup): List<String> = when (last) {
        LastBackup.Failed -> emptyList()
        is LastBackup.Loaded -> if (last.verified == null) listOf(BackupTexts.NO_BACKUP) else emptyList()
    }

    fun latestAttempt(state: BackupRun.State): List<String> = if (state.attempt == null) emptyList() else listOf(time(state.attempt.startedAtMs))

    /** The date in the one form of the app, with a clock of 24 hours. Neither asks the device for its language or its clock setting. */
    private fun time(ms: Long): String = Instant.ofEpochMilli(ms).let { SchedulePresentation.absoluteDate(it, zone) + ", " + clock.format(it.atZone(zone)) }
}
