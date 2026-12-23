package nz.myinspection.core.application

import java.io.*
import nz.myinspection.core.backup.format.*

/** The data of the app on disk. A backup holds [staging] as its StagingFolder. */
class AppDataFiles(val database: File, val mediaRoot: File, val staging: File)

sealed interface DataSnapshot {
    /** The caller deletes the staging folder after it read the [sources]. */
    class Ready internal constructor(internal val sources: List<BackupSourceFile>) : DataSnapshot
    sealed interface Problem : DataSnapshot
    /** Active rows name these files and they are not in the media folder. */
    data class MissingFiles(val relPaths: List<String>) : Problem
    data object Failed : Problem
}

/** The files of a full backup: the database at one moment and each file that an active row of that moment names. The copy of the database goes into [folder]. */
internal fun ApplicationAssembly.takeSnapshot(files: AppDataFiles, folder: File = files.staging): DataSnapshot = DataSnapshot.Failed
