package nz.myinspection.core.report.importing.commit

import java.io.File
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.PathSegments

/** One recovery run: the inspection ids discarded or found committed, and the file names of the markers it kept. */
internal data class ImportRecoveryResult(val discarded: List<String> = emptyList(), val committed: List<String> = emptyList(), val retained: List<String> = emptyList())

/** Resolves the commit attempts that the markers in [markerDir] record, in file-name order. The import receipt decides:
 *  the draft transaction writes it last, so a receipt means the whole draft committed. Writes no database row. */
internal class ImportCommitRecovery(private val db: MyInspectionDatabase, private val mediaRoot: File, private val markerDir: File) {
    fun run(): ImportRecoveryResult {
        val (discarded, committed, retained) = List(3) { mutableListOf<String>() }
        val names = markerDir.list()?.sorted().orEmpty()
        for (name in names) {
            // A lone marker temporary: publishing starts only after the marker is in place, so no photo exists.
            if (name.endsWith(".import.tmp") && name.removeSuffix(".tmp") !in names) NoFollowLeafDeletion.delete(markerDir, name)
            if (!name.endsWith(".import")) continue
            val marker = parse(name)
            if (marker == null) { retained.add(name); continue }
            val hasReceipt = db.reportInterchangeQueries.selectImportReceiptByInspection(marker.inspectionId).executeAsOneOrNull() != null
            val cleared = if (hasReceipt) clearAttempt(marker.inspectionId) else discard(marker)
            when {
                !cleared -> retained.add(name)
                hasReceipt -> committed.add(marker.inspectionId)
                else -> discarded.add(marker.inspectionId)
            }
        }
        return ImportRecoveryResult(discarded, committed, retained)
    }

    /** Deletes each photo the marker names, then the attempt files, directory and marker. False keeps the marker for the next run. */
    fun discard(marker: ImportCommitMarker): Boolean {
        val photos = marker.photoIds.map { NoFollowLeafDeletion.delete(mediaRoot, MediaPaths.photoRelPath(marker.propertyId, marker.inspectionId, it)) }
        return photos.all { it } && clearAttempt(marker.inspectionId)
    }

    /** Deletes each regular file of the attempt directory, the directory once it is an empty plain one, then the marker last. */
    fun clearAttempt(inspectionId: String): Boolean {
        val parts = "$inspectionId.parts"
        val files = File(markerDir, parts).list().orEmpty().map { NoFollowLeafDeletion.delete(markerDir, "$parts/$it") }
        return files.all { it } && deleteEmptyDirectory(markerDir.toPath().toAbsolutePath().resolve(parts)) &&
            NoFollowLeafDeletion.delete(markerDir, "$inspectionId.import")
    }

    /** Deletes one empty directory entry that is not a link, junction or other alias; an absent directory counts as deleted. */
    private fun deleteEmptyDirectory(dir: Path): Boolean {
        val attributes = try { Files.readAttributes(dir, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS) } catch (_: NoSuchFileException) { return true }
        if (!attributes.isDirectory || attributes.isSymbolicLink || attributes.isOther) return false
        if (dir.toRealPath() != markerDir.toPath().toRealPath().resolve(dir.fileName)) return false
        return runCatching { Files.deleteIfExists(dir) }.isSuccess // a directory that is not empty throws
    }

    /** The marker in file [name], or null when it does not parse, holds an unsafe id or is named for another inspection. */
    private fun parse(name: String): ImportCommitMarker? {
        val lines = runCatching { File(markerDir, name).readLines(Charsets.US_ASCII) }.getOrNull() ?: return null
        val wellFormed = lines.size >= 4 && lines[0] == ImportCommitMarker.HEADER && Regex("[0-9a-f]{64}").matches(lines[3]) &&
            name == "${lines[2]}.import" && (lines.subList(1, 3) + lines.drop(4)).all(PathSegments::isSafe)
        return if (wellFormed) ImportCommitMarker(lines[1], lines[2], lines[3], lines.drop(4)) else null
    }
}
