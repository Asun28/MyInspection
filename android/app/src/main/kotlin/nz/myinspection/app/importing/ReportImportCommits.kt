package nz.myinspection.app.importing

import android.content.Context
import java.io.File
import nz.myinspection.app.media.ImportPhotoJpegEncoder
import nz.myinspection.app.media.ImportPhotoPublishing
import nz.myinspection.app.media.PhotoRuntimeStorage
import nz.myinspection.app.platform.AndroidAppStorageEnvironment
import nz.myinspection.app.platform.AppStoragePolicy
import nz.myinspection.app.platform.SecureStorageNamespace
import nz.myinspection.app.platform.StorageLocation
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.media.PhotoQualityProfile
import nz.myinspection.core.report.importing.commit.ImportCommitter
import nz.myinspection.core.report.importing.commit.ImportPhotoEncoder
import nz.myinspection.core.report.importing.commit.ImportPhotoPublisher

/** Every storage and adapter choice of the report-import committer. A JVM test reads it without the Android runtime. */
internal class ReportImportCommitParts(
    val mediaRoot: File, val markerDir: File, val durableRoot: File, val encoder: ImportPhotoEncoder, val publisher: ImportPhotoPublisher,
) {
    /** The three directories share one type, so each goes by name. */
    fun committer(db: MyInspectionDatabase): ImportCommitter = ImportCommitter(
        db, mediaRoot = mediaRoot, markerDir = markerDir, durableRoot = durableRoot, encoder = encoder, publisher = publisher,
    )
}

/** Builds the app's report-import committer: photos in the media root, markers in the staging namespace. */
object ReportImportCommits {
    /**
     * Markers go to `<staging>/report-import`, outside the media root that orphan cleanup scans. The durable root is the
     * no-backup root, not the staging directory, which may not exist yet: staging forces each directory up to that root.
     */
    internal fun parts(mediaRoot: File, staging: StorageLocation, profile: PhotoQualityProfile): ReportImportCommitParts =
        ReportImportCommitParts(
            mediaRoot = mediaRoot,
            markerDir = File(staging.directory, MARKER_DIRECTORY),
            durableRoot = staging.root.directory,
            encoder = ImportPhotoJpegEncoder(profile),
            publisher = ImportPhotoPublishing,
        )

    fun create(context: Context, db: MyInspectionDatabase, profile: PhotoQualityProfile): ImportCommitter = parts(
        PhotoRuntimeStorage.from(context).mediaRoot,
        AppStoragePolicy(AndroidAppStorageEnvironment(context)).location(SecureStorageNamespace.STAGING_METADATA),
        profile,
    ).committer(db)

    private const val MARKER_DIRECTORY = "report-import"
}
