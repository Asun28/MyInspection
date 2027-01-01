package nz.myinspection.app.feature.backup

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import nz.myinspection.app.export.backup.BackupOutcome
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
        LastBackup.Failed -> listOf(BackupTexts.LAST_NOT_READ)
        is LastBackup.Loaded -> last.verified?.let { backup ->
            listOfNotNull(time(backup.verifiedAtMs), BackupTexts.SCOPE, last.details?.let { BackupTexts.dataTime(time(it.dataTimeMs)) },
                BackupTexts.counts(last.details?.inspections, backup.photoFiles), last.details?.documentName?.takeUnless(String::isBlank)?.let(BackupTexts::document))
        } ?: listOf(BackupTexts.NO_BACKUP)
    }

    fun latestAttempt(state: BackupRun.State): List<String> {
        val attempt = state.attempt ?: return listOf(BackupTexts.NO_ATTEMPT)
        val started = BackupTexts.started(time(attempt.startedAtMs))
        state.phase?.let { return listOf(BackupTexts.phase(it), started) }
        return listOfNotNull(BackupTexts.outcome(attempt.outcome), started,
            BackupTexts.unfinished(attempt.documentName, attempt.outcome).takeIf { attempt.unfinished },
            BackupTexts.unused(attempt.documentName).takeIf { !attempt.unfinished && attempt.outcome !in listOf(BackupOutcome.VERIFIED, BackupOutcome.DOCUMENT_NOT_EMPTY) },
            BackupTexts.FILES_STAY.takeIf { attempt.filesStay })
    }

    /** The label of the one action of the page, or null while a backup runs. After a failure it is the recovery. */
    fun action(state: BackupRun.State): String? = if (state.phase != null) null else state.attempt?.let { BackupTexts.recovery(it.outcome) } ?: BackupTexts.BACK_UP

    /** The date in the one form of the app, with a clock of 24 hours. Neither asks the device for its language or its clock setting. */
    private fun time(ms: Long): String = Instant.ofEpochMilli(ms).let { SchedulePresentation.absoluteDate(it, zone) + ", " + clock.format(it.atZone(zone)) }
}
