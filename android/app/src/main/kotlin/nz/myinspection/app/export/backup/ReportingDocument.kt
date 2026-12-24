package nz.myinspection.app.export.backup

/** The phases of a backup, in their order. The app encrypts while it writes, so [ENCRYPTING] ends when the provider took the first bytes. */
enum class BackupPhase { PREPARING, ENCRYPTING, WRITING, VERIFYING }

class ReportingDocument(private val document: DocumentAccess, private val report: (BackupPhase, Long) -> Unit) : DocumentAccess by document
