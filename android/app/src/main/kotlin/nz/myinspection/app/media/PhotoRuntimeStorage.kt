package nz.myinspection.app.media

import android.content.Context
import java.io.File
import nz.myinspection.core.application.PhotoRun
import nz.myinspection.core.history.PhotoReadable
import nz.myinspection.core.media.PhotoQualityProfileSource

/** Single runtime composition point for the private media root and SQLDelight database name. */
data class PhotoRuntimeStorage(
    val mediaRoot: File,
    val databaseName: String,
) {
    /** The photo port of the history reads: whether the asset file of a rel path is readable under [mediaRoot]. */
    fun photoReadable(): PhotoReadable = PhotoReadable { relPath -> MediaFileStore.photoAssetExists(mediaRoot, relPath) }

    /** Holds the copy of an original while its import runs. It is not in [mediaRoot], so no backup and no restore takes it. */
    private val importCopies get() = File(mediaRoot.parentFile, "photo-import")

    /** Deletes what an import left: see [deleteImportCopies]. */
    fun clearImportCopies() = deleteImportCopies(importCopies)

    /** Stores chosen photos under [mediaRoot] with their records in [photoRun]. The copy of an original is in a folder next to that root while its import runs. */
    fun photoImport(photoRun: PhotoRun, profiles: PhotoQualityProfileSource): PhotoImport =
        PhotoImport(importCopies) { source, tempDir, photoId, target ->
            storedOrThrow(photoId, photoRun::storedPath) { photoRun.storing { PhotoImportPipeline.ingest(source, tempDir, photoId, mediaRoot, target, photoRun, photoRun::activeAssets, profiles) } ?: PhotoIngestOutcome.Unavailable }
        }

    /** Stores photos of the camera under [mediaRoot] with their records in [photoRun]. No file holds the photo before its own staged file. */
    fun cameraPhotos(photoRun: PhotoRun, profiles: PhotoQualityProfileSource): CameraPhotos =
        CameraPhotos(profiles, { PhotoMemoryBudget.transientBytes() }, AndroidCameraSteps(mediaRoot, photoRun))

    companion object {
        const val DATABASE_NAME = "myinspection.db"

        fun from(context: Context): PhotoRuntimeStorage =
            PhotoRuntimeStorage(mediaRoot = File(context.filesDir, "media"), databaseName = DATABASE_NAME)
    }
}
