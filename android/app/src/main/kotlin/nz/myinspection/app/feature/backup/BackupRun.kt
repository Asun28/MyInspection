package nz.myinspection.app.feature.backup

import androidx.compose.runtime.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.core.application.FullBackupResult
import nz.myinspection.core.db.ClockMs

/** The document that the user chose with the system picker. [provider] is the authority of [uri]. [name] is null if the provider gave none. */
class BackupDocument(val uri: String, val provider: String, val name: String?)

/** The backup run of the process. No page owns it, so a run goes on when its page or its activity goes, and nothing cancels it. Construct it off the main thread. */
class BackupRun(
    /** Makes the backup in the document that it gets. */
    private val backup: (DocumentAccess) -> DocumentBackup, private val access: DocumentAccess,
    private val attempts: BackupAttemptStore, private val details: BackupDetailsStore,
    private val clock: ClockMs, private val oneRun: OneRun,
) {
    /** While a backup runs, it has a [phase] and the [bytes] that the provider took, and [attempt] says what stays if the process ends now.
     *  Without a [phase], [attempt] is the latest one that ended. Nothing here is about the last verified backup, which BackupStatus reads. */
    class State(val phase: BackupPhase?, val bytes: Long, val attempt: BackupAttempt?)

    var state by mutableStateOf(State(null, 0, attempts.read())); private set

    /** Starts a backup and takes over [runPassword]. While another one runs, it changes no state and returns false. */
    fun start(document: BackupDocument, runPassword: RunPassword): Boolean {
        // Until the run opens the document for writing, it is as the user left it, and it can be an older backup.
        var attempt = BackupAttempt(0, document.name, unfinished = false)
        var stayed = false
        return oneRun.start(runPassword, begin = {
            stayed = state.attempt?.filesStay == true
            attempt = attempt.copy(startedAtMs = clock.nowMs())
            state = State(BackupPhase.PREPARING, 0, attempt)
        }, body = {
            store(attempt) // The process can end at any later point, and then this stays.
            backup(ReportingDocument(access) { phase, bytes ->
                if (phase == BackupPhase.ENCRYPTING) { attempt = attempt.copy(unfinished = true); store(attempt) }
                state = State(phase, bytes, attempt)
            }).run(document.uri, document.provider, it.characters)
        }, end = {
            val done = it.getOrNull(); val full = done?.backup?.getOrNull()
            // A backup that did not start deleted no older files. After an exception nobody knows.
            val stay = if (done == null || full?.result == FullBackupResult.NotStarted) stayed else full?.filesStay != false
            attempt = attempt.copy(outcome = done?.outcome() ?: BackupOutcome.UNEXPECTED, unfinished = done?.unfinished == true, filesStay = stay)
            (full?.result as? FullBackupResult.Verified)?.let { verified ->
                runCatching { details.write(BackupDetails(verified.receiptId, attempt.startedAtMs, verified.inspections, document.name)) }
            }
            store(attempt)
            state = State(null, 0, attempt)
        })
    }

    /** A preferences file that cannot be written stops no backup. */
    private fun store(attempt: BackupAttempt) { runCatching { attempts.write(attempt) } }
}
