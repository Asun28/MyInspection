package nz.myinspection.app.export.backup

import nz.myinspection.core.application.*
import nz.myinspection.core.media.archive.*

/** [backup] is the result of the run, or the exception that ended it. [failure] is why the provider failed, if that ended the backup.
 *  [unfinished]: this run tried to write, and no receipt says that the document holds a whole backup. The app does not delete it, because it
 *  cannot know that no other program uses it. Without [unfinished] the document is as it was, or it holds the verified backup. */
data class DocumentBackupResult(val backup: Result<FullBackupRun>, val failure: DocumentFailure?, val unfinished: Boolean)

/** One full backup into one document (ADR-0006, section 4). Blocking: call it off the main thread. */
class DocumentBackup(private val backup: FullBackup, private val files: AppDataFiles, private val appVersion: String, private val access: DocumentAccess) {
    /** [provider] is the authority of [uri]. The caller clears [passphrase]. */
    fun run(uri: String, provider: String, passphrase: CharArray): DocumentBackupResult {
        val store = DocumentStore(access)
        val run = runCatching { backup.run(files, store, ArchiveIdentity("SAF_DOCUMENT", provider, uri, null), passphrase, appVersion) }
        val result = run.getOrNull()?.result
        // With another result the archive failed before the provider did, for example with bytes that do not decrypt before a close that fails.
        val failure = store.failure.takeIf { result == FullBackupResult.Failed(ArchiveReceiptFailure.VERIFY_UNAVAILABLE) }
        return DocumentBackupResult(run, failure, unfinished = store.attempted && result !is FullBackupResult.Verified)
    }
}
