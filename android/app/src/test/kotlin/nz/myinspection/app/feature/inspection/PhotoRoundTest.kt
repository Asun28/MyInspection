package nz.myinspection.app.feature.inspection

import java.lang.reflect.Proxy
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*

/** The photo run of a room on the camera page: which item is next, what moves it, and what it tells. */
class PhotoRoundTest {
    private val draft = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.EVERY_RATED_ITEM, listOf(CaptureRoom(RoomProgress("r", "k", "KITCHEN", 3, 0, false, true),
        listOf("oven", "sink", "tap").map { CaptureItem(it, it.replaceFirstChar(Char::uppercase), emptyList(), null, null, emptyList()) })))
    private fun run(answer: () -> Any) = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PhotoRun::class.java)) { _, method, args -> assertEquals(listOf<Any?>("items", "i", "r"), listOf(method.name, *args)); answer() } as PhotoRun
    private fun round(vararg ids: String, rateOk: Boolean = true) = assertNotNull(run { ids.map { PhotoRunItem(it, rated = false) } }.round("i", "r", rateOk))

    /** A camera page whose photos go to [round]. A test completes each save. */
    private class Camera(val round: PhotoRound) {
        val saves = mutableListOf<Triple<String, PhotoPick, Boolean>>(); val answers = mutableListOf<CompletableDeferred<PhotoProblem?>>()
        val page = CameraPage<String>(CoroutineScope(Dispatchers.Unconfined), { 7 }, { awaitCancellation() }) { photo -> round.save { pick, ok -> saves += Triple(photo, pick, ok); CompletableDeferred<PhotoProblem?>().also(answers::add).await() } }
        fun take(photo: String, problem: PhotoProblem? = null) { page.take { photo }; answers.last().complete(problem) }
    }

    @Test
    fun `a run starts with the items of core in their order, and without an item or after a failed read there is none`() {
        val camera = Camera(round("sink", "oven")); listOf("a", "b").forEach { camera.take(it) }
        assertEquals(listOf("sink", "oven").map { PhotoPick("r", it, "") }, camera.saves.map { it.second })
        assertEquals(listOf(null, null), listOf(run { emptyList<PhotoRunItem>() }, run { error("disk") }).map { it.round("i", "r", true) })
        assertEquals(listOf("Photograph 1 item", "Photograph 12 items"), listOf(1, 12).map(::photographLabel))
    }

    @Test
    fun `only a photo that core has moves the run, and a second try is for the same item with the same rating choice`() {
        for (rateOk in listOf(true, false)) {
            val camera = Camera(round("oven", "sink", rateOk = rateOk)); val round = camera.round
            camera.page.take { "a" }; assertEquals("Oven, 1 of 2", round.words(draft))
            camera.answers[0].complete(PhotoProblem.NOT_STORED); assertEquals(listOf<Any?>("Oven, 1 of 2", "a" to PhotoProblem.NOT_STORED), listOf(round.words(draft), camera.page.failed))
            camera.page.retry(); camera.answers[1].complete(null); assertEquals("Sink, 2 of 2", round.words(draft))
            assertEquals(List(2) { Triple("a", PhotoPick("r", "oven", ""), rateOk) }, camera.saves)
        }
    }

    @Test
    fun `Skip moves on without a save, and not during a save, while a failed photo waits or after the last item`() {
        val camera = Camera(round("oven", "sink", "tap")); val round = camera.round
        camera.page.take { "a" }; round.skip(camera.page); camera.answers[0].complete(PhotoProblem.NOT_STORED); round.skip(camera.page); assertEquals("Oven, 1 of 3", round.words(draft))
        camera.page.retry(); camera.answers[1].complete(null); round.skip(camera.page); assertEquals(listOf<Any?>("Tap, 3 of 3", 2), listOf(round.words(draft), camera.saves.size))
        repeat(2) { round.skip(camera.page) }; assertEquals(listOf<Any?>("1 of 3 items photographed", null), listOf(round.words(draft), round.pick))
    }

    @Test
    fun `the end counts each photo once, and a photo after it goes to no item`() {
        fun end(vararg ids: String) = Camera(round(*ids)).also { camera -> ids.forEach { camera.take(it) } }
        assertEquals(listOf("All 2 items photographed", "1 item photographed"), listOf(end("oven", "sink"), end("oven")).map { it.round.words(draft) })
        end("oven").run { page.take { "b" }; assertEquals(listOf<Any?>(1, "b" to PhotoProblem.NOT_STORED, "1 item photographed"), listOf(saves.size, page.failed, round.words(draft))) }
        assertEquals("1 of 2", round("oven", "sink").words(null))
    }

    @Test
    fun `two saves for one item move the run once`() {
        val round = round("oven", "sink", "tap"); val answers = List(2) { CompletableDeferred<PhotoProblem?>() }
        answers.forEach { CoroutineScope(Dispatchers.Unconfined).launch { round.save { _, _ -> it.await() } } }
        answers.forEach { it.complete(null) }; assertEquals("Sink, 2 of 3", round.words(draft))
    }
}
