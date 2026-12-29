package nz.myinspection.app.media

import java.io.File
import java.lang.reflect.Proxy
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import nz.myinspection.core.application.PhotoRun
import nz.myinspection.core.media.MediaPaths

/** The way from the id of a photo to its file. The decode of the file needs Android. */
class SmallPhotoTest {
    /** Gives [storedPath] and fails at each other call, so the read asks core for nothing else. */
    private fun photoRun(storedPath: (String) -> String?) = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PhotoRun::class.java)) { _, method, args ->
        assertEquals("storedPath", method.name)
        storedPath(args[0] as String)
    } as PhotoRun

    private fun photoPath(inspection: String, photo: String) = MediaPaths.photoRelPath(MediaTestDirs.OWN_PROPERTY, inspection, photo)

    @Test
    fun `only an active photo with a regular file at a safe path is read`() = MediaTestDirs.use { dirs ->
        val stored = photoPath("inspection-1", "photo-1")
        dirs.write(stored, "a picture")
        dirs.write("other.jpg", "not a photo")
        File(dirs.root, photoPath("inspection-1", "folder")).mkdirs()
        val outside = File(dirs.container, "outside").also { it.mkdirs() }
        File(outside, "photo-1.jpg").writeText("not of the app")
        dirs.alias(File(dirs.root, "photos/${MediaTestDirs.OWN_PROPERTY}/linked"), outside)
        val paths = mapOf(
            "stored" to stored,
            "no file" to photoPath("inspection-1", "photo-2"),
            "a folder" to photoPath("inspection-1", "folder"),
            "not in the photo folders" to "other.jpg",
            "out of the media root" to "../media/$stored",
            "through a link" to photoPath("linked", "photo-1"),
        )
        val run = photoRun { id -> if (id == "closed database") throw IllegalStateException("closed") else paths[id] }
        val storage = PhotoRuntimeStorage(dirs.root, PhotoRuntimeStorage.DATABASE_NAME)

        val read = (paths.keys + "unknown photo" + "closed database").associateWith { id -> storage.readStored(run, id) { it.readText() } }

        assertEquals(mapOf("stored" to "a picture"), read.filterValues { it != null })
    }

    @Test
    fun `a failed read and ended memory give nothing, and a cancellation and another Error go through`() = MediaTestDirs.use { dirs ->
        val stored = photoPath("inspection-1", "photo-1")
        dirs.write(stored, "a picture")
        val storage = PhotoRuntimeStorage(dirs.root, PhotoRuntimeStorage.DATABASE_NAME)
        fun readThatThrows(failure: Throwable): String? = storage.readStored(photoRun { stored }, "photo-1") { throw failure }

        assertFailsWith<CancellationException> { readThatThrows(CancellationException("cancelled")) }
        assertFailsWith<StackOverflowError> { readThatThrows(StackOverflowError()) }
        assertEquals(listOf(null, null), listOf(IllegalArgumentException("no size"), OutOfMemoryError()).map(::readThatThrows))
    }
}
