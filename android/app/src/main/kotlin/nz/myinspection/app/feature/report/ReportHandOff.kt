package nz.myinspection.app.feature.report

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.application.ReportExportOutcome.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.exporting.VerifiedReportArtifact
import nz.myinspection.core.report.pdf.PdfExportQuality

/** The ways to give another app a copy of the report. */
enum class HandOff(val label: String) {
    OPEN("Open PDF"), SHARE("Share PDF");

    /** Gives the app that the user chooses a temporary right to read [link], and nothing else. It has no subject and no text, so it names no property. */
    fun intent(link: Uri): Intent {
        if (this == OPEN) return Intent(Intent.ACTION_VIEW).setDataAndType(link, PDF).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val send = Intent(Intent.ACTION_SEND).setType(PDF).putExtra(Intent.EXTRA_STREAM, link).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, link) // the flag grants the links of the clip data, not of the extra, and createChooser copies both to the share sheet
        return Intent.createChooser(send, null)
    }

    private companion object { const val PDF = "application/pdf" }
}

/** The report of [id] for [audience] as core verifies it now, or null when core gives none. Blocking, for a minute or more. */
fun ReportExports.verified(id: String, audience: Audience): VerifiedReportArtifact? =
    when (val outcome = exportPdf(id, audience, PdfExportQuality.MEDIUM)) {
        is AlreadyThere -> outcome.artifact
        is Made -> outcome.artifact
        else -> null
    }

/**
 * Opens another app with a new link from [link]. Null when it opened, else the text for the user.
 * Call it on the main thread, in a scope that ends when the user leaves the page. [link] verifies the report, makes the copy and moves this work off the main thread.
 * It gives null when core gives no report. [start] starts the intent on the main thread, and gives false when Android finds no app for it.
 */
suspend fun <L : Any> handOff(link: suspend () -> L?, start: (L) -> Boolean): String? {
    val made = runCatching { link() } // also an OutOfMemoryError: core can make the report again, with its large photos
    currentCoroutineContext().ensureActive() // the user left the page: no text, and no other app opens
    val copy = made.getOrElse { return "Couldn’t prepare a copy of the report, so no other app opened. Try again." }
        ?: return "The app couldn’t verify the report again, so no other app opened."
    return try {
        if (start(copy)) null else "Android found no app for this PDF. Install an app that opens PDFs, and then try again."
    } catch (_: RuntimeException) { // such as a SecurityException, when the other app lets no app open it
        "Couldn’t open the other app, so it didn’t get the report."
    }
}
