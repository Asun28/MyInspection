package nz.myinspection.app.feature.report

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.time.*
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.exporting.*

/** Links to copies of verified reports, for other apps. The provider of the manifest gives a file only to an app with a grant for its link. */
class ReportLinks(context: Context) {
    private val app = context.applicationContext
    private val copies = ReportCopies(app.filesDir)

    /** The content URI of a new copy of [artifact]. The other app sees [name], the type and the size, and no path. Null when the stored report changed or is gone. Blocking. */
    fun link(artifact: VerifiedReportArtifact, name: String): Uri? =
        copies.copy(artifact)?.let { FileProvider.getUriForFile(app, "${app.packageName}.reports", it, name) }
}

/** The name of a report outside of this app, for example "Routine inspection 2026-12-28, tenant report.pdf": [title], the New Zealand day that the report prints for [at],
 * and the reader. It holds no address and no name of a person, because each app that gets the file shows it. */
fun reportFileName(title: String, at: Long, audience: Audience) =
    "$title ${Instant.ofEpochMilli(at).atZone(ZoneId.of("Pacific/Auckland")).toLocalDate()}, ${audience.name.lowercase()} report.pdf"
