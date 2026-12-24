package nz.myinspection.core.report.exporting

import java.io.File
import java.io.OutputStream
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.StreamDigest
import nz.myinspection.core.media.StreamDigests
import nz.myinspection.core.report.pdf.PdfArtifactPaths

/** The PDF report files under the private storage [root]. It reads and writes no database. */
internal class ReportFiles(private val root: File) {
    /** Stub: it creates the folder and writes straight to the target. */
    fun write(relPath: String, write: (OutputStream) -> Unit): StreamDigest {
        val target = File(root, relPath)
        target.parentFile.mkdirs()
        return StreamDigests.writeAndClose(target.outputStream(), write)
    }

    /** Whether the file at [relPath] exists and has exactly the bytes of [digest]. A read error propagates. */
    fun holds(relPath: String, digest: StreamDigest): Boolean {
        val file = resolve(relPath)
        if (!file.isFile) return false
        return try {
            file.inputStream().use { StreamDigests.verify(it, digest) }
            true
        } catch (_: IllegalStateException) {
            false
        }
    }

    /** The file of [relPath]. It throws for a path that is no report path, and for one that reaches an alias or a non-regular file. */
    private fun resolve(relPath: String): File {
        require(PdfArtifactPaths.isReportRelPathShape(relPath)) { "not a report path: $relPath" }
        check(NoFollowLeafDeletion.isSafe(root, relPath)) { "the path reaches an alias or a non-regular file: $relPath" }
        return File(root, relPath)
    }
}
