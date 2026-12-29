package nz.myinspection.core.report.exporting

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.util.UUID
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.SystemClockMs
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.StreamDigest
import nz.myinspection.core.media.StreamFileStager

/**
 * Copies of verified reports for other apps, in the folder reports/export/copies of the private storage [root]. The provider shares only this folder, so no
 * other app gets a path of a report, a photo or the database. A copy says nothing about a delivery. Blocking: call it off the main thread.
 */
class ReportCopies(private val root: File, private val clock: ClockMs = SystemClockMs) {
    /**
     * A new copy of [artifact] under a random name, with the bytes that its receipt names. Null when the stored report changed or is gone.
     * It first deletes the files here that are older than a day. An app that got a younger copy can still read it. A failure to read or write is thrown.
     */
    fun copy(artifact: VerifiedReportArtifact): File? = copy(artifact, beforeRead = {})

    internal fun copy(artifact: VerifiedReportArtifact, beforeRead: () -> Unit): File? = synchronized(LOCK) {
        val relPath = "$FOLDER/${UUID.randomUUID()}.pdf"
        check(NoFollowLeafDeletion.isSafe(root, relPath)) { "the folder for copies reaches an alias" }
        for (file in File(root, FOLDER).listFiles().orEmpty()) {
            if (file.isFile && clock.nowMs() - file.lastModified() > DAY_MS) NoFollowLeafDeletion.delete(root, "$FOLDER/${file.name}")
        }
        val report = ReportFiles(root).open(artifact.relPath) ?: return null
        val target = File(root, relPath)
        val staged = report.use { bytes -> StreamFileStager.stage(target) { beforeRead(); bytes.copyTo(it) } }
        StreamFileStager.useAndDiscard(staged) {
            if (staged.digest != StreamDigest(artifact.sha256, artifact.byteSize)) null
            else Files.move(staged.file.toPath(), target.toPath(), ATOMIC_MOVE).toFile()
        }
    }

    private companion object {
        const val FOLDER = "reports/export/copies" // one level below the folder of any property, so no report stands here
        const val DAY_MS = 24 * 60 * 60 * 1000L
        val LOCK = Any() // one for the process: two calls at the same time could delete one old file
    }
}
