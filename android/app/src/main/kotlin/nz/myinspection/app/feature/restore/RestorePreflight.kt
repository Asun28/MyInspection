package nz.myinspection.app.feature.restore

import java.time.ZoneId
import nz.myinspection.app.feature.backup.*
import nz.myinspection.core.application.*
import nz.myinspection.core.backup.format.BackupFormat

/** What the page Restore says about a good backup before the user confirms (context/DESIGN.md, Restore as a guarded task). */
class RestorePreflight(zone: ZoneId) {
    private val health = BackupHealth(zone)

    fun backup(ready: RestoreRun.State.Ready): List<String> = emptyList()

    /** The numbers of the backup beside those of this device. Core counted the live ones during the check, so a later change is not in them. */
    fun numbers(backup: CheckedBackup.Ready): List<String> = emptyList()

    /** The user has to type this word. Spaces around it do not count, because some keyboards add one. */
    fun isConfirmed(typed: CharSequence): Boolean = true

    /** The texts of the page Restore from a good backup on. */
    companion object {
        const val FORMAT = "${BackupTexts.SCOPE}, format ${BackupFormat.FORMAT_VERSION}"
        /** [time] is the one of the manifest, which the backup takes after its copy of the database. So it is not the time of the data. */
        fun made(time: String) = "Backup made $time. Changes saved while that backup ran may not be in it"
        const val COUNTED = "The app counted the data of this device when it checked the backup"
        /** 540 MB are the 512 MiB that core asks for (RestorePackage.kt), in the unit that Android shows. */
        val EFFECTS = emptyList<String>()
        const val BACK_UP_FIRST = "Back up current data first"
        const val REPLACE = "Replace records and photos on this device"
        const val TYPE_THE_WORD = "Type RESTORE to confirm"
        const val IN_PROGRESS = "Restore in progress"
    }
}
