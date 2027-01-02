package nz.myinspection.app.feature.restore

import java.time.ZoneId
import nz.myinspection.app.export.backup.BackupOutcome
import nz.myinspection.app.feature.backup.*
import nz.myinspection.core.application.*
import nz.myinspection.core.backup.format.BackupFormat

/** What the page Restore says about a good backup before the user confirms (context/DESIGN.md, Restore as a guarded task). */
class RestorePreflight(zone: ZoneId) {
    private val health = BackupHealth(zone)

    fun backup(ready: RestoreRun.State.Ready): List<String> =
        listOf(RestoreTexts.document(ready.name), made(health.time(ready.backup.madeAtMs)), FORMAT)

    /** The numbers of the backup beside those of this device. Core counted the live ones during the check, so a later change is not in them. */
    fun numbers(backup: CheckedBackup.Ready): List<String> {
        fun line(what: String, count: (RestoreNumbers) -> Int) = "$what: ${count(backup.backup)} in the backup, ${count(backup.live)} on this device"
        return listOf(line("Properties") { it.properties }, line("Inspections") { it.inspections }, line("Photo files") { it.photos }, COUNTED)
    }

    /** All that the user reads before the confirmation: that the backup is good, what it is, its numbers, and what the restore does. */
    fun lines(ready: RestoreRun.State.Ready): List<String> = listOf(GOOD) + backup(ready) + numbers(ready.backup) + EFFECTS

    /** What the user has to know about the latest [backup] before the confirmation: it runs, or the app knows of no verified backup from it. Null: there is nothing to say. */
    fun latest(backup: BackupRun.State): String? =
        if (backup.phase != null) BACKUP_RUNS else backup.attempt?.outcome?.takeIf { it != BackupOutcome.VERIFIED }?.let { noNewBackup(BackupTexts.outcome(it)) }

    /** A restore never waits behind a backup, because that backup can still fail. */
    fun canReplace(typed: CharSequence, backup: BackupRun.State): Boolean = backup.phase == null && isConfirmed(typed)

    /** The user has to type this word. Spaces around it do not count, because some keyboards add one. */
    fun isConfirmed(typed: CharSequence): Boolean = typed.trim().contentEquals("RESTORE")

    /** The texts of the page Restore from a good backup on. */
    companion object {
        const val GOOD = "Backup checked. Its files are complete, and the app can use its database"
        const val FORMAT = "${BackupTexts.SCOPE}, format ${BackupFormat.FORMAT_VERSION}"
        /** [time] is the one of the manifest, which the backup takes after its copy of the database. So it is not the time of the data. */
        fun made(time: String) = "Backup made $time. Changes saved while that backup ran may not be in it"
        const val COUNTED = "The app counted the data of this device when it checked the backup"
        /** 540 MB are the 512 MiB that core asks for (RestorePackage.kt), in the unit that Android shows. */
        val EFFECTS = listOf("The restore deletes the records and photos on this device and puts those of the backup in their place",
            "Records and photos that are not in the backup are lost. This cannot be undone", "Settings and report PDFs are not in the backup. Both stay on this device",
            "The app no longer opens the report PDFs that it made before the restore. For an inspection in the backup, you can generate the report again on the page of its property",
            "The restore needs 540 MB of free space", "The app has copied the backup, so the restore works without the provider of the file", "The app closes for the restore. Open it again if it does not open by itself")
        const val BACK_UP_FIRST = "Back up current data first"
        const val BACKUP_RUNS = "A backup is running. Wait until it ends. Then type the word"
        /** The end of a good backup can be missing in the record of its attempt (T5-BACKUP-ACTION). So this does not say that there is no backup. */
        fun noNewBackup(outcome: String) = "The app could not confirm that the latest backup attempt made a verified backup: $outcome"
        const val REPLACE = "Replace records and photos on this device"
        const val TYPE_THE_WORD = "Type RESTORE to confirm"
        const val IN_PROGRESS = "Restore in progress"
    }
}
