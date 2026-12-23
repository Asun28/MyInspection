package nz.myinspection.app.media

import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.core.media.MediaPaths

class PhotoRuntimeStorageTest {
    @Test
    fun `photoReadable reads the asset files under its own media root only`() = MediaTestDirs.use { dirs ->
        val written = MediaPaths.photoRelPath(MediaTestDirs.OWN_PROPERTY, "inspection-1", "photo-1")
        val missing = MediaPaths.photoRelPath(MediaTestDirs.OWN_PROPERTY, "inspection-1", "photo-2")
        dirs.write(written, "jpeg")
        val own = PhotoRuntimeStorage(dirs.root, PhotoRuntimeStorage.DATABASE_NAME).photoReadable()
        val other = PhotoRuntimeStorage(dirs.container, PhotoRuntimeStorage.DATABASE_NAME).photoReadable()

        assertEquals(listOf(true, false, false),
            listOf(own.isReadable(written), own.isReadable(missing), other.isReadable(written)))
    }
}
