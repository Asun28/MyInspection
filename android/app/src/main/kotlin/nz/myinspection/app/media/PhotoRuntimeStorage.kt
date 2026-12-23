package nz.myinspection.app.media

import android.content.Context
import java.io.File
import nz.myinspection.core.history.PhotoReadable

/** Single runtime composition point for the private media root and SQLDelight database name. */
data class PhotoRuntimeStorage(
    val mediaRoot: File,
    val databaseName: String,
) {
    /** The photo port of the history reads: whether the asset file of a rel path is readable under [mediaRoot]. */
    fun photoReadable(): PhotoReadable = PhotoReadable { relPath -> MediaFileStore.photoAssetExists(mediaRoot, relPath) }

    companion object {
        const val DATABASE_NAME = "myinspection.db"

        fun from(context: Context): PhotoRuntimeStorage =
            PhotoRuntimeStorage(mediaRoot = File(context.filesDir, "media"), databaseName = DATABASE_NAME)
    }
}
