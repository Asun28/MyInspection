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

/** Stages one commit attempt: verified bytes, then the whole marker, then each photo in [partsDir] and the publisher. */
internal class ImportMediaStaging(
    private val markerDir: File, private val mediaRoot: File,
    private val encoder: ImportPhotoEncoder, private val publisher: ImportPhotoPublisher,
) {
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

    /** Writes the marker to its temporary, forces it, moves it into place atomically and forces each changed directory. */
    private fun writeMarker(marker: ImportCommitMarker) {
        val dir = markerDir.toPath().toAbsolutePath()
        val created = generateSequence(dir) { it.parent }.takeWhile { Files.notExists(it) }.toList()
        val temp = Files.createDirectories(dir).resolve("${marker.inspectionId}.import.tmp")
        created.forEach { forceDirectory(it.parent) }
        val bytes = ByteBuffer.wrap(marker.lines().joinToString("\n", postfix = "\n").toByteArray(Charsets.US_ASCII))
        FileChannel.open(temp, CREATE_NEW, WRITE).use { channel ->
            while (bytes.hasRemaining()) channel.write(bytes)
            channel.force(true)
        }
        Files.move(temp, markerFile(marker.inspectionId).toPath(), ATOMIC_MOVE)
        forceDirectory(dir)
    }
    /** Forces a directory's entries to storage. Windows cannot open a directory as a channel; NTFS journals the entries. */
    private fun forceDirectory(dir: Path) { if (File.separatorChar == '/') FileChannel.open(dir, READ).use { it.force(true) } }
}
