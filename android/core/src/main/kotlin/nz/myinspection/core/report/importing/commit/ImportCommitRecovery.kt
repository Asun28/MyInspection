package nz.myinspection.core.report.importing.commit

import java.io.File
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.MediaPaths
import nz.myinspection.core.media.NoFollowLeafDeletion
import nz.myinspection.core.media.PathSegments

/** One recovery run: the inspection ids discarded or found committed, and the file names of the markers and temporaries it kept. */
internal data class ImportRecoveryResult(val discarded: List<String> = emptyList(), val committed: List<String> = emptyList(), val retained: List<String> = emptyList())

/** Resolves the commit attempts that the markers in [markerDir] record, in file-name order. The import receipt decides:
 *  the draft transaction writes it last, so a receipt means the whole draft committed. Writes no database row. */
internal class ImportCommitRecovery(private val db: MyInspectionDatabase, private val mediaRoot: File, private val markerDir: File) {
    private val root = markerDir.toPath().toAbsolutePath()
    /** An absent marker directory is empty and an unlistable one throws. A lone marker temporary is deleted: no photo precedes the marker. */
    fun run(): ImportRecoveryResult {
        val (discarded, committed, retained) = List(3) { mutableListOf<String>() }
        val names = if (attributes(root) == null) emptyList() else Files.newDirectoryStream(root).use { entries -> entries.map { it.fileName.toString() } }.sorted()
        for (name in names) {
            if (name.endsWith(".import.tmp") && name.removeSuffix(".tmp") !in names && !NoFollowLeafDeletion.delete(markerDir, name)) retained.add(name)
            if (!name.endsWith(".import")) continue
            val marker = parse(name)
            if (marker == null) { retained.add(name); continue }
            val hasReceipt = db.reportInterchangeQueries.selectImportReceiptByInspection(marker.inspectionId).executeAsOneOrNull() != null
            val cleared = if (hasReceipt) clearAttempt(marker.inspectionId) else discard(marker)
            if (!cleared) retained.add(name) else (if (hasReceipt) committed else discarded).add(marker.inspectionId)
        }
        return ImportRecoveryResult(discarded, committed, retained)
    }

    /** Deletes each photo the marker names, then the attempt files, directory and marker. False keeps the marker for the next run. */
    fun discard(marker: ImportCommitMarker): Boolean =
        marker.photoIds.map { NoFollowLeafDeletion.delete(mediaRoot, MediaPaths.photoRelPath(marker.propertyId, marker.inspectionId, it)) }.all { it } && clearAttempt(marker.inspectionId)

    /** Deletes each regular file of the attempt directory, the directory once it is an empty plain one, then the marker last. */
    fun clearAttempt(inspectionId: String): Boolean =
        File(markerDir, "$inspectionId.parts").list().orEmpty().map { NoFollowLeafDeletion.delete(markerDir, "$inspectionId.parts/$it") }.all { it } &&
            deleteEmptyDirectory(root.resolve("$inspectionId.parts")) && NoFollowLeafDeletion.delete(markerDir, "$inspectionId.import")

    /** Deletes an empty plain directory by its canonical path, as NoFollowLeafDeletion does: never a link or junction, never through
     *  an alias (of the marker directory or above it). Absent counts as deleted; a directory that is not empty throws, so false. */
    private fun deleteEmptyDirectory(dir: Path): Boolean {
        val attributes = attributes(dir) ?: return true
        if (!attributes.isPlain() || attributes(root)?.isPlain() != true) return false
        return root.toRealPath().resolve(dir.fileName).let { canonical -> dir.toRealPath() == canonical && runCatching { Files.deleteIfExists(canonical) }.isSuccess }
    }
    private fun attributes(path: Path) = try { Files.readAttributes(path, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS) } catch (_: NoSuchFileException) { null }
    private fun BasicFileAttributes.isPlain() = isDirectory && !isSymbolicLink && !isOther
    /** The marker in file [name], or null when it does not parse, holds an unsafe id or is named for another inspection. */
    private fun parse(name: String): ImportCommitMarker? {
        val lines = runCatching { File(markerDir, name).readLines(Charsets.US_ASCII) }.getOrNull() ?: return null
        val wellFormed = lines.size >= 4 && lines[0] == ImportCommitMarker.HEADER && Regex("[0-9a-f]{64}").matches(lines[3]) &&
            name == "${lines[2]}.import" && (lines.subList(1, 3) + lines.drop(4)).all(PathSegments::isSafe)
        return if (wellFormed) ImportCommitMarker(lines[1], lines[2], lines[3], lines.drop(4)) else null
    }
}
