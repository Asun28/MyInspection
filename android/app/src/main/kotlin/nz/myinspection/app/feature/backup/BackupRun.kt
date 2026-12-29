package nz.myinspection.app.feature.backup

import androidx.compose.runtime.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.core.application.FullBackupResult
import nz.myinspection.core.db.ClockMs

/** The document that the user chose with the system picker. [provider] is the authority of [uri]. [name] is null if the provider gave none. */
class BackupDocument(val uri: String, val provider: String, val name: String?)

/** The backup run of the process. No page owns it, so a run goes on when its page or its activity goes, and nothing cancels it. */
class BackupRun(
    /** Makes the backup in the document that it gets. */
    private val backup: (DocumentAccess) -> DocumentBackup, private val access: DocumentAccess,
    private val clock: ClockMs, private val oneRun: OneRun,
) {
    /** While a backup runs, it has a [phase] and the [bytes] that the provider took, and [attempt] says what stays if the process ends now.
     *  Without a [phase], [attempt] is the latest one that ended. Nothing here is about the last verified backup, which BackupStatus reads. */
    class State(val phase: BackupPhase?, val bytes: Long, val attempt: BackupAttempt?)

    var state by mutableStateOf(State(null, 0, null)); private set

    /** The stub of the RED run. */
    fun start(document: BackupDocument, password: RunPassword): Boolean = true
}
