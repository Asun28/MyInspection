package nz.myinspection.app.feature.report

import nz.myinspection.core.application.ReportExports
import nz.myinspection.core.report.Audience
import nz.myinspection.core.report.exporting.VerifiedReportArtifact

fun ReportExports.verified(id: String, audience: Audience): VerifiedReportArtifact? = null

suspend fun <L : Any> handOff(link: suspend () -> L?, start: (L) -> Boolean): String? = null
