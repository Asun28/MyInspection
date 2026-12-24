package nz.myinspection.app.export.backup

import kotlin.test.*
import nz.myinspection.core.application.*
import nz.myinspection.core.media.archive.ArchiveReceiptFailure

class BackupOutcomeTest {
    private fun outcome(result: FullBackupResult, failure: DocumentFailure? = null) =
        DocumentBackupResult(Result.success(FullBackupRun(result, filesStay = false)), failure, unfinished = false).outcome()

    @Test fun `each result has its outcome, and only a verified backup is verified`() {
        assertEquals(BackupOutcome.VERIFIED, outcome(FullBackupResult.Verified("r", 1)))
        assertEquals(BackupOutcome.UNEXPECTED, DocumentBackupResult(Result.failure(OutOfMemoryError()), null, unfinished = true).outcome())
        assertEquals(BackupOutcome.NOT_STARTED, outcome(FullBackupResult.NotStarted))
        assertEquals(listOf(BackupOutcome.FILES_MISSING, BackupOutcome.DATA_NOT_READ, BackupOutcome.DATABASE_DAMAGED),
            listOf(DataSnapshot.MissingFiles(listOf("a")), DataSnapshot.Failed, DataSnapshot.DamagedDatabase).map { outcome(FullBackupResult.NoSnapshot(it)) })
        assertEquals(mapOf(DocumentFailure.UNAVAILABLE to BackupOutcome.PROVIDER_UNAVAILABLE, DocumentFailure.ACCESS_DENIED to BackupOutcome.ACCESS_DENIED,
            DocumentFailure.FULL to BackupOutcome.DESTINATION_FULL, DocumentFailure.NOT_EMPTY to BackupOutcome.DOCUMENT_NOT_EMPTY, null to BackupOutcome.DATA_NOT_READ),
            (DocumentFailure.entries + null).associateWith { outcome(FullBackupResult.Failed(ArchiveReceiptFailure.VERIFY_UNAVAILABLE), it) })
        assertEquals(mapOf(ArchiveReceiptFailure.RECEIPT_INCOMPLETE to BackupOutcome.UNEXPECTED, ArchiveReceiptFailure.VERIFY_IDENTITY_MISMATCH to BackupOutcome.UNEXPECTED,
            ArchiveReceiptFailure.VERIFY_READBACK_MISMATCH to BackupOutcome.CHECK_FAILED), (ArchiveReceiptFailure.entries - ArchiveReceiptFailure.VERIFY_UNAVAILABLE).associateWith { outcome(FullBackupResult.Failed(it)) })
    }
}
