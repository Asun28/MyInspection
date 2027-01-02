package nz.myinspection.app.feature.inspection

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*

/** The last photo on the camera page: what it offers, and how a defect is stored during a photo run. */
class LastShotTest {
    private fun item(id: String, status: String?, allowed: List<String> = listOf("GOOD", "FAIR", "POOR", "NOT_APPLICABLE")) = CaptureItem(id, id.replaceFirstChar(Char::uppercase), allowed, status, "$id note", emptyList())
    private fun draft(vararg items: CaptureItem, type: String = "ROUTINE") = CaptureDraft("i", "p", type, 0, ItemPhotoPolicy.EVERY_RATED_ITEM, listOf("q" to items.map { it.copy(status = "FAIR", note = "other") }, "r" to items.toList()).map { (id, list) -> CaptureRoom(RoomProgress(id, "k", "KITCHEN", 3, 0, false, true), list) })

    /** A camera in a photo run of two items. [core] is the draft that core holds, where another room has the same items, each Fair with another note. A test completes each photo and each status, and can hold the reads. */
    private inner class Camera(var core: CaptureDraft? = draft(item("oven", "GOOD"), item("sink", "GOOD")), var reads: CompletableDeferred<Unit> = CompletableDeferred(Unit)) {
        val scope = CoroutineScope(Dispatchers.Unconfined); val saves = mutableListOf<List<Any>>(); val answers = mutableListOf<CompletableDeferred<Boolean>>(); val photos = mutableListOf<CompletableDeferred<PhotoProblem?>>()
        val shot = LastShot(scope, { reads.await(); core }) { saves += listOf(it.inspectionId, it.roomInstanceId, it.answers.single()); CompletableDeferred<Boolean>().also(answers::add).await() }
        val round = PhotoRound("r", listOf("oven", "sink"), rateOk = true); val page = CameraPage<String>(scope, { 7 }, { awaitCancellation() }) { round.save { pick, _ -> shot.added(pick) { CompletableDeferred<PhotoProblem?>().also(photos::add).await() } } }
        fun take(problem: PhotoProblem? = null) { page.take { "a" }; photos.last().complete(problem) }
        fun choose(vararg statuses: String) = statuses.forEach { shot.choose(it, page) }
    }

    @Test
    fun `the last photo offers the adverse statuses of its own item with the status that core holds`() {
        fun offer(core: CaptureDraft?, id: String? = "oven") = Camera(core).run { runBlocking { shot.added(PhotoPick("r", id, "")) { null } }; listOf(shot.photo?.stableId, shot.item?.status, shot.choices) }
        val annual = draft(item("oven", null, listOf("NO_ISSUE", "SIGNIFICANT_DEFECT", "MONITOR")), type = "ANNUAL")
        assertEquals(listOf(listOf("oven", "GOOD", listOf("FAIR", "POOR")), listOf("oven", null, listOf("SIGNIFICANT_DEFECT", "MONITOR")), listOf(null, null, emptyList<String>()), listOf("oven", null, emptyList<String>())),
            listOf(offer(draft(item("sink", "POOR"), item("oven", "GOOD"))), offer(annual), offer(annual, id = null), offer(null)))
        Camera().run { take(); take(PhotoProblem.NOT_STORED); assertEquals(listOf("oven", "GOOD"), listOf(shot.photo?.stableId, shot.item?.status)) }
    }

    @Test
    fun `one tap stores a defect with the stored note, and the run stays at the item it had reached`() = Camera().run {
        choose("FAIR"); take(); choose("GOOD", "NOT_APPLICABLE", "MONITOR"); assertEquals(0, saves.size); choose("POOR"); core = draft(item("oven", "POOR"), item("sink", "GOOD")); answers[0].complete(true); choose("POOR")
        assertEquals(listOf<Any?>("POOR", null, "Sink, 2 of 2"), listOf(shot.item?.status, shot.problem, round.words(core)))
        take(); choose("FAIR"); assertEquals(listOf("oven" to "POOR", "sink" to "FAIR").map { (id, status) -> listOf("i", "r", ItemAnswer(id, status, "$id note")) }, saves)
    }

    @Test
    fun `no status starts during a capture or a save or while a photo waits, and nothing starts beside a status`() = Camera().run {
        take(); assertTrue(shot.isFree(page)); page.take { "b" }; choose("FAIR"); assertFalse(shot.isFree(page)); photos.last().complete(PhotoProblem.NOT_STORED); choose("FAIR"); assertEquals(0, saves.size)
        page.retry(); reads = CompletableDeferred(); photos.last().complete(null); choose("FAIR"); assertEquals(listOf<Any?>("oven", false, 0), listOf(shot.photo?.stableId, shot.isFree(page), saves.size)); reads.complete(Unit); assertEquals("sink", shot.photo?.stableId)
        choose("FAIR", "POOR"); assertEquals(listOf<Any>(1, false, true), listOf(saves.size, shot.isFree(page), shot.isBusy))
        answers[0].complete(false); choose("POOR"); assertEquals(listOf<Any>(1, false, false), listOf(saves.size, shot.isFree(page), shot.isBusy))
    }

    @Test
    fun `a status that core did not confirm waits for a second try or is given up, unless core holds it`() {
        Camera().run { take(); choose("FAIR"); core = draft(item("oven", "FAIR")); answers[0].complete(false); assertEquals(listOf(null, true), listOf(shot.problem, shot.isFree(page))) }
        Camera().run { take(); choose("FAIR"); take(); core = draft(item("oven", "GOOD"), item("sink", "FAIR")); answers[0].complete(false); assertEquals("sink", shot.photo?.stableId); assertNotNull(shot.problem) } // the page did not ask isFree
        Camera().run { take(); choose("FAIR"); runBlocking { shot.added(PhotoPick("q", "oven", "")) { null } }; answers[0].complete(false); assertEquals("FAIR", shot.item?.status); assertNotNull(shot.problem) } // the same item of another room
        for (left in listOf(draft(item("oven", "GOOD")), null)) Camera().run {
            take(); choose("FAIR"); core = left; answers[0].complete(false); assertNotNull(shot.problem); repeat(2) { shot.retry() }; shot.keepRecorded(); assertNotNull(shot.problem); answers[1].complete(false)
            assertEquals(listOf<Any?>(2, saves[0], "Couldn’t save Fair for Oven in Kitchen."), listOf(saves.size, saves[1], shot.problem))
            shot.keepRecorded(); shot.retry(); assertEquals(listOf<Any?>(null, true, 2), listOf(shot.problem, shot.isFree(page), saves.size))
        }
        Camera().run { take(); choose("FAIR"); answers[0].complete(false); shot.retry(); core = null; answers[1].complete(true); assertNull(shot.problem) }
    }

    @Test
    fun `Close waits for the status, and a failed status keeps the camera open`() = listOf(true, false).forEach { isSaved -> Camera().run {
        take(); choose("FAIR"); shot.close(page); assertFalse(page.isClosed); reads = CompletableDeferred(); answers[0].complete(isSaved); shot.close(page); assertFalse(page.isClosed); reads.complete(Unit); assertEquals(isSaved, page.isClosed)
        if (!isSaved) { shot.close(page); shot.retry(); answers[1].complete(true); assertFalse(page.isClosed); shot.close(page); assertTrue(page.isClosed) }
    } }
}
