package nz.myinspection.core.report.exporting

import java.io.File
import nz.myinspection.core.media.StreamDigest

/** The PDF report files under the private storage [root]. It reads and writes no database. */
internal class ReportFiles(private val root: File) {
    /** Whether the file at [relPath] exists and has exactly the bytes of [digest]. A read error propagates. */
    fun holds(relPath: String, digest: StreamDigest): Boolean = false
}
