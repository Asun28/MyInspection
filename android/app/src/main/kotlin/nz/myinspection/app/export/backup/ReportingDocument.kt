package nz.myinspection.app.export.backup

import java.io.InputStream
import java.io.OutputStream

/** The phases of a backup, in their order. The app encrypts while it writes, so [ENCRYPTING] ends when the provider took the first bytes. */
enum class BackupPhase { PREPARING, ENCRYPTING, WRITING, VERIFYING }

/**
 * The [document] of one backup. It tells [report] each phase after PREPARING, and how many bytes of the archive the provider took so far.
 * [report] runs on the thread of the backup, for [BackupPhase.ENCRYPTING] and [BackupPhase.VERIFYING] before the document is opened. It must not throw.
 */
class ReportingDocument(private val document: DocumentAccess, private val report: (BackupPhase, Long) -> Unit) : DocumentAccess {
    /** Null until the document is opened for writing. A read before that only looks for content. */
    private var written: Long? = null

    override fun openForWrite(uri: String): OutputStream? {
        var bytes = 0L
        written = bytes
        report(BackupPhase.ENCRYPTING, bytes)
        val out = document.openForWrite(uri) ?: return null
        return object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()))
            override fun write(source: ByteArray, from: Int, count: Int) {
                out.write(source, from, count)
                bytes += count
                written = bytes
                report(BackupPhase.WRITING, bytes)
            }
            override fun flush() = out.flush()
            override fun close() = out.close()
        }
    }

    override fun openForRead(uri: String): InputStream? {
        written?.let { report(BackupPhase.VERIFYING, it) }
        return document.openForRead(uri)
    }
}
