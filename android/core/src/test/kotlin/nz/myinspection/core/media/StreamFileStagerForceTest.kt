package nz.myinspection.core.media

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The force of a staged file to the storage device: it runs between the close of the producer output and the
 * verification read, a force failure takes the existing cleanup path, and the default force keeps the digest.
 * kotlin.test on TestNG runs every method on one instance, so each test builds its own recording list.
 */
class StreamFileStagerForceTest {
    @Test
    fun `the force runs once after the output closes and before the verification read with every byte in the file`() = inTempDir { directory ->
        val events = mutableListOf<String>()
        val produced = ByteArray(70_000) { index -> (index % 251).toByte() }

        val staged = StreamFileStager.stageWith(
            target = File(directory, "photo.jpg"),
            producer = { it.write(produced) },
            openOutput = { file -> RecordingOutput(file.outputStream(), events) },
            openInput = { file ->
                events += "verify-open"
                file.inputStream()
            },
            force = { file ->
                events += "force"
                assertContentEquals(produced, file.readBytes(), "the file holds every produced byte when the force runs")
            },
        )

        assertEquals(listOf("close", "force", "verify-open"), events)
        assertEquals(70_000L, staged.digest.sizeBytes)
    }

    @Test
    fun `a force failure removes the temporary file and is thrown`() = inTempDir { directory ->
        val failure = IOException("force failed")

        val thrown = assertFailsWith<IOException> {
            StreamFileStager.stageWith(
                target = File(directory, "photo.jpg"),
                producer = { it.write(1) },
                force = { throw failure },
            )
        }

        assertSame(failure, thrown)
        assertEquals(emptyList(), directory.listFiles()!!.toList(), "no temporary file and no target file")
    }

    @Test
    fun `the default force keeps the size and the digest of the staged bytes`() = inTempDir { directory ->
        val staged = StreamFileStager.stage(File(directory, "photo.jpg")) { it.write("abc".toByteArray(Charsets.US_ASCII)) }

        assertTrue(staged.file.exists())
        assertEquals(3L, staged.digest.sizeBytes)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", staged.digest.sha256)
    }

    private fun inTempDir(block: (File) -> Unit) {
        val directory = Files.createTempDirectory("stager-force").toFile()
        try {
            block(directory)
        } finally {
            directory.deleteRecursively()
        }
    }

    private class RecordingOutput(private val target: OutputStream, private val events: MutableList<String>) : OutputStream() {
        override fun write(value: Int) = target.write(value)

        override fun write(buffer: ByteArray, offset: Int, length: Int) = target.write(buffer, offset, length)

        override fun close() {
            events += "close"
            target.close()
        }
    }
}
