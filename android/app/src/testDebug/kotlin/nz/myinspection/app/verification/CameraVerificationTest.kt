package nz.myinspection.app.verification

import java.io.File
import kotlin.test.*
import nz.myinspection.app.feature.inspection.*

/** T2-CAP2-UI-CAMERA-FIT: the device check needs the longest message that the camera page can show. */
class CameraVerificationTest {
    @Test
    fun `the message of the host is at least as long as each one that the template can give`() {
        val template = File("../../data/templates/routine-v2.json").readText()
        fun longest(key: String) = Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"").findAll(template).maxOf { it.groupValues[1].length }
        val words = listOf(longest("textEn"), longest("room"), PhotoProblem.entries.maxOf { it.words.length }, "Couldn’t save the photo for  in . ".length)
        assertTrue(cameraDraft.failure(cameraPick, cameraProblem).length >= words.sum(), "$words")
    }
}
