package nz.myinspection.app.feature.report

import java.io.*
import nz.myinspection.app.export.backup.*
import nz.myinspection.core.application.ReportExports
import nz.myinspection.core.media.*
import nz.myinspection.core.media.archive.ArchiveIdentity
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.exporting.*

/** What came of saving a report into a document that the user chose. A text says only what the app knows, and names the next step where one is known. */
enum class ReportSaving(val text: String) {
    TAKEN("Android took the whole report for the file you chose."),
    ACCESS_DENIED("The app wasn’t allowed to use the file you chose. Choose another folder."),
    FULL("There isn’t enough space to save the report. Free some space or choose another folder."),
    UNAVAILABLE("The app couldn’t use the file you chose. Choose a new file name or another folder."),
    NOT_EMPTY("The file you chose already has content, so the app didn’t change it. Choose a new file name."),
    NOT_WHOLE("The app read the file back, and its content doesn’t match the report. Choose a new file name or another folder."),
    REPORT_CHANGED("The report in this app changed or is gone, so the app didn’t save it."),
    /** The private copy could not be made, or not be read while the document was open. */
    NOT_PREPARED("The app couldn’t copy the report. Try again."),
}

fun isRefusal(saved: String) = false

fun ReportExports.saveTo(uri: String, id: String, audience: Audience, saver: ReportSaver) = ""

/** Saves a verified report into a document. It asks core for a private copy first, so a report that changed never reaches the document. */
class ReportSaver(private val copies: ReportCopies, private val access: DocumentAccess) {
    /** The text for the user after [artifact] was written to the document [uri] and read back from there. Blocking: call it off the main thread. */
    fun save(artifact: VerifiedReportArtifact, uri: String): String {
        val copy = try { copies.copy(artifact) } catch (_: Exception) { return ReportSaving.NOT_PREPARED.text } ?: return ReportSaving.REPORT_CHANGED.text
        val store = DocumentStore(access)
        val target = ArchiveIdentity("SAF_DOCUMENT", null, uri, null)
        val outcome = try {
            store.write(target) { out -> copy.inputStream().use { it.copyTo(out) } }
            store.reopen(target).input.use { StreamDigests.verify(it, StreamDigest(artifact.sha256, artifact.byteSize)) }
            ReportSaving.TAKEN
        } catch (_: IllegalStateException) { // other bytes came back
            ReportSaving.NOT_WHOLE
        } catch (_: IOException) {
            when (store.failure) {
                DocumentFailure.ACCESS_DENIED -> ReportSaving.ACCESS_DENIED
                DocumentFailure.FULL -> ReportSaving.FULL
                DocumentFailure.UNAVAILABLE -> ReportSaving.UNAVAILABLE
                DocumentFailure.NOT_EMPTY -> ReportSaving.NOT_EMPTY
                null -> ReportSaving.NOT_PREPARED
            }
        } finally { copy.delete() }
        return if (store.attempted && outcome != ReportSaving.TAKEN) "${outcome.text} $UNFINISHED" else outcome.text
    }

    private companion object { const val UNFINISHED = "The file may hold a part of the report. The app doesn’t delete it." }
}
