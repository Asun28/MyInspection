package nz.myinspection.app.media

import java.io.File
import nz.myinspection.core.report.importing.commit.ImportPhotoPublisher

/** SKELETON: publishes nothing. */
object ImportPhotoPublishing : ImportPhotoPublisher {
    override fun publish(staged: File, mediaRoot: File, relPath: String) = Unit
}
