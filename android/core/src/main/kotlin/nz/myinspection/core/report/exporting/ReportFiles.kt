package nz.myinspection.core.report.exporting

import java.io.DataInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardOpenOption.READ
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.StreamDigest
import nz.myinspection.core.media.StreamDigests
import nz.myinspection.core.media.StreamFileStager
import nz.myinspection.core.report.pdf.PdfArtifactPaths

/** The PDF report files under the private storage [root]. It reads and writes no database. */
internal class ReportFiles(private val root: File) {
    /**
     * Writes one PDF through [write] and returns its digest: temporary sibling, close, force, reopen, verify, atomic move, verify again.
     * The caller has no receipt for [relPath], so a file or a temporary file of this report is what an interrupted attempt left: it is replaced.
     * A failure before the move leaves the file at [relPath] as it was.
     */
    fun write(relPath: String, write: (OutputStream) -> Unit): StreamDigest {
        val target = resolve(relPath)
        val folder = Files.createDirectories(target.parentFile.toPath())
        val stale = Regex("${Regex.escape(target.name)}-\\d+\\.tmp") // the names that File.createTempFile gives in the stager
        folder.listDirectoryEntries().filter { stale.matches(it.name) }.forEach { Files.deleteIfExists(it) }
        val staged = StreamFileStager.stage(target, write)
        StreamFileStager.useAndDiscard(staged) {
            val head = DataInputStream(staged.file.inputStream()).use { input -> ByteArray(5).also(input::readFully) }
            check(head.decodeToString() == "%PDF-") { "the writer gave no PDF for $relPath" }
            Files.move(staged.file.toPath(), target.toPath(), ATOMIC_MOVE)
        }
        // A crash must not undo the move, so each folder up to the root is forced. Windows, a test host, cannot open a folder.
        if (File.separatorChar == '/') {
            generateSequence(target.parentFile) { it.parentFile }.takeWhile { it.startsWith(root) }
                .forEach { dir -> FileChannel.open(dir.toPath(), READ).use { it.force(true) } }
        }
        check(holds(relPath, staged.digest)) { "the published report changed: $relPath" }
        return staged.digest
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

    /** The bytes of the report at [relPath], or null when it has no file. The caller compares them with a digest. */
    fun open(relPath: String): InputStream? = resolve(relPath).takeIf { it.isFile }?.inputStream()

    /** The file of [relPath]. It throws for a path that is no report path, and for one that reaches an alias or a non-regular file. */
    private fun resolve(relPath: String): File {
        require(PdfArtifactPaths.isReportRelPathShape(relPath)) { "not a report path: $relPath" }
        check(NoFollowLeafDeletion.isSafe(root, relPath)) { "the path reaches an alias or a non-regular file: $relPath" }
        return File(root, relPath)
    }
}
