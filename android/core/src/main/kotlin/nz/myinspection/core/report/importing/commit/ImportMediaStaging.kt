package nz.myinspection.core.report.importing.commit

import java.io.File
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardOpenOption.*
import java.util.Collections.unmodifiableList
import nz.myinspection.core.media.ContentHash
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.StreamFileStager

/** Encodes one imported source image file into the JPEG bytes that are published. */
fun interface ImportPhotoEncoder { fun encode(source: File, output: OutputStream) }
/** Publishes a staged JPEG at relPath under mediaRoot: creates the parent and never replaces a file. */
fun interface ImportPhotoPublisher { fun publish(staged: File, mediaRoot: File, relPath: String) }

/** The durable recovery marker of one commit attempt: ids and the source digest only, no source path or text. */
class ImportCommitMarker(val propertyId: String, val inspectionId: String, val sourceSha256: String, photoIds: List<String>) {
    val photoIds: List<String> = unmodifiableList(photoIds.toList())
    fun lines(): List<String> = listOf(HEADER, propertyId, inspectionId, sourceSha256) + photoIds
    companion object { const val HEADER = "MYINSPECTION-IMPORT-MARKER-1" }
}

/** Stages one commit attempt: verified bytes, the whole marker, then each photo in [partsDir] and the publisher.
 *  durableRoot is a directory whose own entry is already durable; markerDir must lie inside it. */
internal class ImportMediaStaging(
    private val markerDir: File, durableRoot: File, private val mediaRoot: File,
    private val encoder: ImportPhotoEncoder, private val publisher: ImportPhotoPublisher,
) {
    private val root = durableRoot.toPath().toAbsolutePath().normalize()
    private val dir = markerDir.toPath().toAbsolutePath().normalize()
    init { require(dir.startsWith(root)) { "marker directory outside the durable root: $dir" } }

    fun markerFile(inspectionId: String) = File(markerDir, "$inspectionId.import")
    fun partsDir(inspectionId: String) = File(markerDir, "$inspectionId.parts")

    fun stage(plan: ImportCommitPlan, inspectionId: String, photoIds: List<String>, imageBytes: (String) -> ByteArray?) {
        val sources = plan.photos.map { photo ->
            // A copy: the source may reuse one buffer, which would overwrite a verified image.
            val bytes = imageBytes(photo.sourcePart)?.copyOf() ?: throw ImportCommitRejected(ImportCommitRejection.IMAGE_MISSING)
            if (ContentHash.sha256Hex(bytes) != photo.sourceSha256) throw ImportCommitRejected(ImportCommitRejection.IMAGE_DIGEST_MISMATCH)
            bytes
        }
        writeMarker(ImportCommitMarker(plan.propertyId, inspectionId, plan.sourceSha256, photoIds))
        val parts = partsDir(inspectionId).toPath()
        deleting(parts, create = { Files.createDirectory(parts) }) {
            sources.forEachIndexed { index, bytes ->
                val photoId = photoIds[index]
                val scratch = parts.resolve("$photoId.src")
                deleting(scratch, create = { Files.write(scratch, bytes) }) {
                    val staged = StreamFileStager.stage(parts.resolve("$photoId.jpg").toFile()) { encoder.encode(scratch.toFile(), it) }
                    StreamFileStager.useAndDiscard(staged) {
                        publisher.publish(staged.file, mediaRoot, MediaPaths.photoRelPath(plan.propertyId, inspectionId, photoId))
                    }
                }
            }
        }
    }

    /** Runs create and action, then deletes path, also after a failure; a cleanup failure never hides the first one. */
    private fun deleting(path: Path, create: () -> Unit, action: () -> Unit) {
        try { create(); action() } catch (failure: Throwable) {
            runCatching { Files.deleteIfExists(path) }.exceptionOrNull()?.let(failure::addSuppressed)
            throw failure
        }
        Files.deleteIfExists(path)
    }

    /** Writes, forces and atomically moves the marker, then forces its directory and each ancestor up to the durable root,
     *  also existing ones: an earlier attempt may have created them and stopped before their force. */
    private fun writeMarker(marker: ImportCommitMarker) {
        val temp = Files.createDirectories(dir).resolve("${marker.inspectionId}.import.tmp")
        val bytes = ByteBuffer.wrap(marker.lines().joinToString("\n", postfix = "\n").toByteArray(Charsets.US_ASCII))
        FileChannel.open(temp, CREATE_NEW, WRITE).use { channel ->
            while (bytes.hasRemaining()) channel.write(bytes)
            channel.force(true)
        }
        Files.move(temp, markerFile(marker.inspectionId).toPath(), ATOMIC_MOVE)
        generateSequence(dir) { it.parent }.takeWhile { it.startsWith(root) }.forEach(::forceDirectory)
    }
    /** Forces a directory's entries on POSIX (Android). Windows, a test-only host, cannot open a directory as a channel. */
    private fun forceDirectory(dir: Path) { if (File.separatorChar == '/') FileChannel.open(dir, READ).use { it.force(true) } }
}
