package nz.myinspection.app.feature.inspection

import androidx.compose.runtime.derivedStateOf
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.*

/** The draft and the status saves of the capture page, with a store that answers when the test says so. */
class CapturePageTest {
    /** A draft with the item `wall` in each of two rooms, r0 and r1. */
    private fun draft(vararg notes: String?, status: String? = "GOOD") = CaptureDraft("i", "p", "ROUTINE", 0, ItemPhotoPolicy.ADVERSE_ONLY, notes.mapIndexed { i, note ->
        CaptureRoom(RoomProgress("r$i", "R", "R", 1, 0, false, true), listOf(CaptureItem("wall", "Wall", listOf("GOOD", "FAIR"), status, note, emptyList())))
    })
    private val before = draft("A crack", "A stain")
    private val after = draft("A crack", "A dry stain")

    private data class Step(val name: String) : CaptureStep

    private inner class Run {
        val saved = mutableListOf<RoomSave>()
        val answers = List(5) { CompletableDeferred<Boolean>() }
        var stored: CaptureDraft? = before
        var reading = CompletableDeferred(Unit)
        var pause = CompletableDeferred<Unit>()
        var longest = CompletableDeferred<Unit>()
        var undoTime = CompletableDeferred<Unit>()
        val photos = mutableListOf<PhotoPick>()
        val problems = List(3) { CompletableDeferred<PhotoProblem?>() }
        val page = CapturePage(CoroutineScope(Dispatchers.Unconfined), { reading.await(); stored }, { saved += it; answers[saved.size - 1].await() }, { longest.await() }, { pause.await() }, { undoTime.await() }) { photos += it; problems[photos.size - 1].await() }
        fun last() = saved.last().let { listOf<Any>(it.inspectionId, it.roomInstanceId, it.answers.single()) }
    }

    @Test
    fun `a status is stored once with the note of its own item, and the page then waits for the draft that core gives`() = with(Run()) {
        assertEquals(before, page.draft)
        listOf("r1 wall GOOD", "r9 wall FAIR", "r1 roof FAIR", "r1 wall FAIR", "r1 wall FAIR").map { it.split(" ") }.forEach { (room, item, status) -> page.rate(room, item, status) }
        assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A stain")), last())
        stored = after; reading = CompletableDeferred()
        answers[0].complete(true)
        page.rate("r1", "wall", "FAIR")
        assertEquals(listOf(1, false), listOf(saved.size, page.canLeave))
        reading.complete(Unit)
        assertEquals(listOf(after, true), listOf(page.draft, page.canLeave))
        page.rate("r1", "wall", "FAIR")
        assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A dry stain")), last())
    }

    @Test
    fun `a failed save shows what core holds and keeps the page until the save is confirmed or given up`() = with(Run()) {
        page.rate("r0", "wall", "FAIR")
        stored = after; answers[0].complete(false)
        assertEquals(listOf(after, false, false), listOf(page.draft, page.isBusy, page.canLeave))
        page.rate("r1", "wall", "FAIR")
        page.retry(); page.retry(); answers[1].complete(false)
        assertEquals(listOf(saved[0], saved[0], false), saved + page.canLeave)
        page.retry(); answers[2].complete(true)
        assertTrue(page.canLeave)
        with(Run()) { page.rate("r0", "wall", "FAIR"); answers[0].complete(false); page.keepRecorded(); assertTrue(page.canLeave) }
    }

    @Test
    fun `a step goes when a save starts and comes back after it, and any screen can then do it`() = with(Run()) {
        page.ask(Step("room")); assertEquals<CaptureStep?>(Step("room"), page.step)
        page.rate("r0", "wall", "FAIR"); assertNull(page.step)
        page.stepDone(); reading = CompletableDeferred(); answers[0].complete(true); assertNull(page.step)
        reading.complete(Unit); assertEquals<CaptureStep?>(Step("room"), page.step)
        page.stepDone(); page.reread(); assertNull(page.step)
        page.rate("r1", "wall", "FAIR"); page.ask(Step("room")); page.ask(Step("leave")); answers[1].complete(true)
        assertEquals<CaptureStep?>(Step("leave"), page.step)
    }

    @Test
    fun `a failed save holds the step until a second try is stored or the user gives the save up`() = with(Run()) {
        page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); stored = null; answers[0].complete(false)
        page.ask(Step("room"))
        assertEquals(listOf(null, null, before), listOf(page.step, page.draft, page.lastDraft))
        stored = before; page.retry(); answers[1].complete(true)
        assertEquals<CaptureStep?>(Step("leave"), page.step)
        page.stepDone(); page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); stored = after; answers[2].complete(false)
        page.retry(); answers[3].complete(false)
        assertEquals(listOf(null, after, before), listOf(page.step, page.draft, page.lastDraft))
        page.keepRecorded(); assertEquals(listOf(Step("leave"), after), listOf(page.step, page.lastDraft))
    }

    @Test
    fun `a read that throws in core ends without a draft, so the page is not busy for ever`() {
        val page = CapturePage(CoroutineScope(Dispatchers.Unconfined), { readCapture({ throw IllegalStateException("disk") }, "i") }, { false })
        assertEquals(listOf(null, false), listOf(page.draft, page.isBusy))
    }

    @Test
    fun `typed text is stored with the stored status before the page goes on, and a blank note as none`() = with(Run()) {
        page.ask(OpenNote("r1", "wall")); page.ask(Step("room"))
        assertEquals(listOf<Any?>("A stain", 0, Step("room")), listOf(page.note?.text, saved.size, page.step))
        page.type(" A dry stain "); assertNull(page.step); page.type("Gone"); answers[0].complete(true)
        assertEquals(listOf<Any?>("A dry stain", "Gone", null), saved.map { it.answers.single().note } + page.step)
        answers[1].complete(true); assertEquals<CaptureStep?>(Step("room"), page.step)
        page.stepDone(); page.type("  "); page.ask(OpenNote("r0", "wall"))
        assertEquals(listOf(listOf("i", "r1", ItemAnswer("wall", "GOOD", null)), "r1"), listOf(last(), page.note?.roomId))
        answers[2].complete(true); assertEquals(NoteEdit("r0", ItemAnswer("wall", "GOOD", "A crack"), "A crack"), page.note)
        page.type("A stain"); page.rate("r1", "wall", "FAIR"); answers[3].complete(true); page.ask(Step("leave"))
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "A stain")), last())
        with(Run()) {
            stored = before.copy(rooms = before.rooms.map { it.copy(items = it.items + it.items[0].copy(stableId = "door", note = "Gone")) }); page.reread()
            page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.rate("r0", "door", "FAIR"); answers[0].complete(true); page.ask(Step("leave"))
            assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone")), last())
        }
    }

    @Test
    fun `an unchanged note starts no save, also when core holds it with outer spaces`() = with(Run()) {
        stored = draft(" A crack "); page.reread(); page.ask(OpenNote("r0", "wall")); page.ask(Step("leave"))
        assertEquals(listOf<Any?>(" A crack ", 0, Step("leave")), listOf(page.note?.text, saved.size, page.step))
    }

    @Test
    fun `typed text holds the page also when the draft or its item is gone, until the user gives it up`() = listOf(null, draft("A crack")).forEach { lost ->
        with(Run()) {
            page.ask(OpenNote("r1", "wall")); page.type("A dry stain"); page.ask(Step("leave")); page.type("Gone"); stored = lost; answers[0].complete(true)
            assertEquals(listOf(lost, null, 2), listOf(page.draft, page.step, saved.size))
            page.rate("r0", "wall", "FAIR"); answers[1].complete(false)
            assertEquals(listOf("Gone", true, null, listOf("i", "r1", ItemAnswer("wall", "GOOD", "Gone"))), listOf(page.note?.text, page.isNoteFailed, page.step, last()))
            page.keepRecorded()
            assertEquals(listOf(null, Step("leave"), 2, false), listOf(page.note, page.step, saved.size, page.isNoteFailed))
        }
    }

    @Test
    fun `a rating keeps the typed text, its failure is no failed note, and an item without a status has no note`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.rate("r0", "wall", "FAIR")
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "FAIR", "A crack")), last())
        answers[0].complete(false); assertEquals(listOf(false, "Gone"), listOf(page.isNoteFailed, page.note?.text))
        page.retry(); answers[1].complete(true); page.ask(Step("leave"))
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "FAIR", "Gone")), last())
        with(Run()) {
            page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); answers[0].complete(false); page.keepRecorded()
            assertEquals(listOf(null, listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone"))), listOf(page.step, last()))
        }
        with(Run()) { stored = draft(null, status = null); page.reread(); page.ask(OpenNote("r0", "wall")); assertNull(page.note) }
    }

    @Test
    fun `a failed note is stored by a second try, and the text can also be edited again`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("A long crack"); page.ask(Step("leave")); answers[0].complete(false)
        page.type("A longer crack"); page.retry()
        assertEquals(listOf<Any?>("A long crack", "A longer crack", null), saved.map { it.answers.single().note } + page.step)
        answers[1].complete(true); assertEquals<CaptureStep?>(Step("leave"), page.step)
        page.stepDone(); page.type("Gone"); page.ask(Step("leave")); answers[2].complete(false); page.keepEditing()
        assertEquals(listOf("Gone", true, null), listOf(page.note?.text, page.canLeave, page.step))
        page.rate("r0", "wall", "FAIR"); page.ask(Step("leave")); answers[3].complete(false); page.keepEditing()
        assertEquals(saved[3], page.failed)
        assertEquals(listOf(false, true), listOf(KeepNote, Step("leave")).map { next -> with(Run()) { page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.ask(next); answers[0].complete(false); page.isStepAsked } })
        assertEquals(false, Run().page.isStepAsked)
    }

    @Test
    fun `after a failed rating whose read does not show the item, the note goes to core only with the status that a later read gives`() =
        listOf(null, draft("A crack"), draft("A crack", null, status = null)).forEach { unclear -> listOf(true, false).forEach { isReadBefore -> with(Run()) {
            page.ask(OpenNote("r1", "wall")); page.type("Gone"); page.rate("r1", "wall", "FAIR")
            stored = unclear; answers[0].complete(false); page.keepRecorded(); page.ask(Step("leave"))
            assertEquals(listOf(1, true, null, "Gone", before), listOf(saved.size, page.isNoteFailed, page.step, page.note?.text, page.lastDraft))
            page.retry(); assertEquals(listOf<Any?>(1, true), listOf(saved.size, page.isNoteFailed))
            stored = draft("A crack", "A stain", status = "FAIR"); if (isReadBefore) page.reread(); page.retry()
            assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "Gone")), last())
            answers[1].complete(true); assertEquals<CaptureStep?>(Step("leave"), page.step)
        } } }

    @Test
    fun `a note that core stored although its save failed does not stay when the user types the old text again`() = listOf(draft("A crack", "Gone"), draft("A crack"), null).forEach { read ->
        with(Run()) {
            page.ask(OpenNote("r1", "wall")); page.type("Gone"); page.ask(Step("leave")); stored = read; answers[0].complete(false)
            page.keepEditing(); page.type("A stain"); page.ask(Step("leave")); assertNull(page.step)
            stored = draft("A crack", "Gone"); page.retry()
            assertEquals(listOf("i", "r1", ItemAnswer("wall", "GOOD", "A stain")), last())
            answers[1].complete(true); assertEquals<CaptureStep?>(Step("leave"), page.step)
        }
    }

    @Test
    fun `a rating that a second try stores ends the doubt, and a failed note starts a new one, also when the draft cannot be read`() = with(Run()) {
        page.ask(OpenNote("r1", "wall")); page.type("Gone"); page.rate("r1", "wall", "FAIR"); stored = null; answers[0].complete(false)
        page.retry(); answers[1].complete(true); page.ask(Step("leave"))
        assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "Gone")), last())
        answers[2].complete(false); page.keepEditing(); page.type("A stain"); page.ask(Step("leave")); assertEquals(listOf(true, null), listOf(page.isNoteFailed, page.step))
    }

    @Test
    fun `a rating during the doubt only reads the draft again, because its note can be old`() = listOf<CapturePage.() -> Unit>(CapturePage::keepEditing, CapturePage::keepRecorded).forEach { answer ->
        listOf(draft("A crack", null, status = null), draft("A crack"), null).forEach { unclear -> with(Run()) {
            page.ask(OpenNote("r1", "wall")); page.type("Gone"); page.ask(Step("leave")); stored = unclear; answers[0].complete(false)
            page.answer(); stored = draft("A crack", "Gone"); page.rate("r1", "wall", "FAIR"); assertEquals(listOf(1, stored), listOf(saved.size, page.draft))
            page.rate("r1", "wall", "FAIR"); assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "Gone")), last())
        } }
    }

    @Test
    fun `the doubt also counts without an open note, but an item that had no status can be rated again`() = listOf("GOOD" to 1, null to 2).forEach { (status, saves) ->
        with(Run()) {
            stored = draft("A crack", "A stain", status = status); page.reread(); page.rate("r1", "wall", "FAIR")
            stored = draft("A crack", null, status = null); answers[0].complete(false); page.keepRecorded(); page.rate("r1", "wall", "FAIR")
            assertEquals(saves, saved.size)
        }
    }

    @Test
    fun `the doubt about one item leaves the note of another item alone`() = with(Run()) {
        page.rate("r1", "wall", "FAIR"); stored = draft("A crack"); answers[0].complete(false); page.keepRecorded()
        page.ask(OpenNote("r0", "wall")); page.ask(Step("leave")); assertEquals<CaptureStep?>(Step("leave"), page.step)
        stored = before; page.reread(); assertEquals("A crack", page.note?.stored?.note)
    }

    @Test
    fun `typed text can be stored without a step, and a step that waits keeps its place`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("A long crack"); assertFalse(page.isStored)
        page.ask(KeepNote); page.type("A crack"); assertFalse(page.isStored); page.type("A long crack"); answers[0].complete(true)
        assertEquals(listOf<Any?>(true, null, "A long crack"), listOf(page.isStored, page.step, page.note?.text))
        page.ask(KeepNote); assertEquals(listOf<Any?>(1, null), listOf(saved.size, page.step))
        page.rate("r1", "wall", "FAIR"); page.type("Gone"); page.ask(Step("leave")); page.ask(KeepNote); answers[1].complete(true)
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone")), last())
        answers[2].complete(true); assertEquals(listOf<Any?>(3, Step("leave")), listOf(saved.size, page.step))
    }

    @Test
    fun `text typed during a rating that fails is stored after the answer of the user to the failure`() = listOf(null, OpenNote("r1", "wall"), KeepNote, Step("leave")).forEach { asks ->
        with(Run()) {
            page.ask(OpenNote("r0", "wall")); page.rate("r1", "wall", "FAIR"); if (asks is OpenNote) page.ask(asks); page.type("Gone "); answers[0].complete(false)
            if (asks == KeepNote) page.ask(asks)
            assertEquals(1, saved.size)
            if (asks == KeepNote || asks is Step) { page.retry(); answers[1].complete(true) } else page.keepRecorded()
            if (asks is Step) { assertEquals(listOf<Any?>(2, "Gone "), listOf(saved.size, page.note?.text)); page.ask(asks) }
            assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone")), last())
            page.ask(OpenNote("r0", "wall")); answers[saved.lastIndex].complete(true); assertEquals("Gone ", page.note?.text)
        }
    }

    @Test
    fun `a note opens after its rating is stored, also by a second try, and not when the user keeps the recorded status`() = with(Run()) {
        val isStored = derivedStateOf { page.isStored } // as the screen sees it
        page.rate("r0", "wall", "FAIR"); page.ask(OpenNote("r0", "wall")); answers[0].complete(false)
        assertEquals(listOf<Any?>(null, false), listOf(page.note, isStored.value))
        page.retry(); answers[1].complete(true); assertEquals("r0", page.note?.roomId)
        page.rate("r1", "wall", "FAIR"); page.ask(OpenNote("r1", "wall")); answers[2].complete(false); page.keepRecorded()
        assertEquals(listOf<Any?>("r0", true), listOf(page.note?.roomId, isStored.value))
        page.rate("r0", "wall", "FAIR"); stored = null; answers[3].complete(false); page.keepRecorded(); assertFalse(isStored.value)
        stored = before.copy(rooms = before.rooms.map { it.copy(items = it.items + it.items[0].copy(stableId = "door")) }); page.reread(); assertTrue(isStored.value)
        page.ask(OpenNote("r0", "door")); assertEquals("door", page.note?.stored?.stableId)
    }

    @Test
    fun `text whose stored answer is unclear stays after a rating that was given up, and the next request stores it with the status of a new read`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.rate("r0", "wall", "FAIR"); stored = null; answers[0].complete(false); page.keepRecorded()
        assertEquals(listOf<Any?>(1, null, "Gone"), listOf(saved.size, page.failed, page.note?.text))
        stored = draft("A crack", status = "FAIR"); page.ask(KeepNote)
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "FAIR", "Gone")), last())
    }

    @Test
    fun `only a write counts as a save, and only a rating that core gets or has is taken`() = with(Run()) {
        assertTrue(page.rate("r0", "wall", "GOOD")); reading = CompletableDeferred()
        assertEquals(listOf(true, true, false), listOf(page.rate("r0", "wall", "FAIR"), page.isSaving, page.rate("r0", "wall", "GOOD")))
        stored = draft("A crack", null, status = null); answers[0].complete(false); assertEquals(listOf(false, true), listOf(page.isSaving, page.isBusy))
        reading.complete(Unit); page.keepRecorded(); assertFalse(page.rate("r0", "wall", "FAIR"))
        with(Run()) {
            page.rate("r0", "wall", "FAIR"); answers[0].complete(false)
            assertEquals(listOf(true, false, false, 1), listOf(page.rate("r1", "wall", "GOOD"), page.rate("r1", "wall", "FAIR"), page.rate("r9", "wall", "GOOD"), saved.size))
        }
    }

    @Test
    fun `typed text is stored after a pause without a new read, and the next step reads the draft first`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("G")
        val first = pause; pause = CompletableDeferred(); page.type("Gone"); first.complete(Unit)
        assertEquals(0, saved.size)
        stored = draft("Gone", "A stain"); pause.complete(Unit); answers[0].complete(true)
        assertEquals(listOf(1, true, before, null), listOf(saved.size, page.isStored, page.draft, page.step))
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone")), last())
        page.ask(KeepNote); assertEquals(before, page.draft); page.ask(Step("leave")); assertEquals(listOf(1, stored, Step("leave")), listOf(saved.size, page.draft, page.step))
    }

    @Test
    fun `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text`() = with(Run()) {
        pause.complete(Unit)
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); answers[0].complete(true); page.rate("r0", "wall", "FAIR")
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "FAIR", "Gone")), last())
        stored = after; answers[1].complete(true); assertEquals(after, page.draft)
        stored = before; page.type("Gone again"); answers[2].complete(false)
        assertEquals(listOf(true, false, "Gone again", before), listOf(page.isNoteFailed, page.isStepAsked, page.note?.text, page.draft))
        page.retry(); assertEquals(4, saved.size)
        with(Run()) { pause.complete(Unit); page.ask(OpenNote("r0", "wall")); page.type("Gone"); answers[0].complete(true); page.rate("r1", "wall", "FAIR"); assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A stain")), last()) }
        with(Run()) { page.ask(OpenNote("r1", "wall")); stored = after; page.reread(); page.rate("r1", "wall", "FAIR"); assertEquals(listOf("i", "r1", ItemAnswer("wall", "FAIR", "A dry stain")), last()) }
    }

    @Test
    fun `typing without a pause is stored the longest time after its first unsaved change`() = with(Run()) {
        fun next() = longest.also { longest = CompletableDeferred() }
        page.ask(OpenNote("r0", "wall")); page.type("G"); page.type("A crack"); val none = next(); page.type("G"); none.complete(Unit); assertEquals(0, saved.size)
        val first = next(); page.type("Gone"); first.complete(Unit); assertEquals(1, saved.size)
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone")), last())
        answers[0].complete(true); page.type("Gone again"); val old = next(); page.ask(OpenNote("r1", "wall")); answers[1].complete(true)
        page.type("A wet stain"); val new = next(); old.complete(Unit); assertEquals(2, saved.size)
        new.complete(Unit); assertEquals(listOf("i", "r1", ItemAnswer("wall", "GOOD", "A wet stain")), last())
        answers[2].complete(false); page.type("Dry"); page.keepEditing(); longest.complete(Unit); assertEquals(3, saved.size); page.type("Wet"); assertEquals(4, saved.size)
    }

    @Test
    fun `after Keep editing no pause stores the text until the user changes it again`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); page.ask(Step("leave")); answers[0].complete(false)
        page.keepEditing(); pause.complete(Unit); assertEquals(listOf<Any?>(1, "Gone"), listOf(saved.size, page.note?.text))
        page.type("Gone again"); assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone again")), last())
        answers[1].complete(false); page.keepEditing(); page.ask(KeepNote); assertEquals(3, saved.size)
    }

    @Test
    fun `text typed during the save after a pause waits for its own pause or for the longest time`() = listOf(true, false).forEach { isPause -> with(Run()) {
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); val first = pause; pause = CompletableDeferred(); first.complete(Unit)
        page.type("Gone again"); answers[0].complete(true); assertEquals(1, saved.size)
        (if (isPause) pause else longest).complete(Unit); assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Gone again")), last())
    } }

    @Test
    fun `a pause that ends during a save stores the text after that save, unless the user types on`() = listOf(1 to "Dry", 2 to "Gone again").forEach { (saves, text) -> with(Run()) {
        fun end() = pause.also { pause = CompletableDeferred() }.complete(Unit)
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); end(); page.type("Gone again"); end(); if (saves == 1) page.type(text)
        answers[0].complete(true); assertEquals(saves, saved.size); end(); assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", text)), last()); answers[1].complete(false); page.keepEditing(); page.reread(); assertEquals(2, saved.size)
    } }

    @Test
    fun `a step during the save after a pause waits for the new draft`() = with(Run()) {
        pause.complete(Unit)
        page.ask(OpenNote("r0", "wall")); page.type("Gone"); assertEquals(1, saved.size); page.ask(Step("leave")); page.type("Gone"); assertNull(page.step)
        stored = after; answers[0].complete(true)
        assertEquals(listOf(after, Step("leave")), listOf(page.draft, page.step))
    }

    @Test
    fun `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends`() = with(Run()) {
        fun add(phrase: String): String? { page.insert(page.note!!, phrase); return page.note?.text }
        fun undo(): String? { page.undoPhrase(); return page.note?.text }
        page.ask(OpenNote("r0", "wall"))
        assertEquals(listOf<String?>("A crack. Monitor", "A crack"), listOf(add("Monitor"), undo()))
        mapOf(
            "door" to "door. ", "door " to "door. ", "door  " to "door.  ", "door\t" to "door.\t", "door." to "door. ", "door!" to "door! ", "door! " to "door! ", "door?" to "door? ",
            "" to "", "  " to "  ", "Worn.\n door " to "Worn.\n door. ", "door\n " to "door\n ", "door \n" to "door \n", "door\n\n" to "door\n\n", "door\r\n" to "door\r\n",
        ).plus("\n\u000B\u000C\r\u2028\u2029".map { "door$it" to "door$it" }).forEach { (typed, before) ->
            page.type(typed); assertEquals(listOf<String?>(before + "Monitor", typed), listOf(add("Monitor"), undo()))
        }
        add("Monitor"); page.type("Worn"); assertEquals("Worn", undo())
        add("Monitor"); val old = undoTime; undoTime = CompletableDeferred(); add("Clean"); old.complete(Unit)
        assertEquals(listOf<String?>("Worn. Monitor", "Worn. Monitor"), listOf(undo(), undo()))
        add("Clean"); undoTime.complete(Unit); assertEquals("Worn. Monitor. Clean", undo())
    }

    @Test
    fun `a phrase for another text or another note is not added, and one for a stored text is`() = with(Run()) {
        page.ask(OpenNote("r0", "wall")); val first = page.note!!
        page.insert(first, "Monitor"); page.insert(first, "Monitor"); assertEquals("A crack. Monitor", page.note?.text)
        page.type("A long crack"); page.insert(first, "Monitor"); assertEquals("A long crack", page.note?.text)
        val second = page.note!!; pause.complete(Unit); answers[0].complete(true)
        page.insert(second, "Clean"); assertEquals("A long crack. Clean", page.note?.text)
        assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "A long crack. Clean")), last())
        answers[1].complete(true); page.ask(OpenNote("r0", "wall")); assertEquals("A long crack", page.note?.undo)
        page.ask(OpenNote("r1", "wall")); assertEquals(listOf<Any?>("r1", null), listOf(page.note?.roomId, page.note?.undo))
        page.type(first.text); page.insert(first, "Monitor"); assertEquals("A crack", page.note?.text)
        with(Run()) {
            stored = before.copy(rooms = before.rooms.map { it.copy(items = it.items + it.items[0].copy(stableId = "door")) }); page.reread()
            page.ask(OpenNote("r0", "wall")); val wall = page.note!!; page.ask(OpenNote("r0", "door")); page.insert(wall, "Monitor")
            assertEquals(listOf<Any?>("door", wall.text), listOf(page.note?.stored?.stableId, page.note?.text))
        }
    }

    private val pick = PhotoPick("r1", "wall", "content://photo/1")

    @Test
    fun `a chosen photo is stored once, and the page then shows the draft that core gives`() = with(Run()) {
        reading = CompletableDeferred(); page.reread(); page.addPhoto(pick); assertEquals(listOf<Any>(0, false), listOf(photos.size, page.isStored))
        reading.complete(Unit); page.retryPhoto()
        assertEquals(listOf<Any>(listOf(pick), true, false, false, false), listOf(photos, page.isSaving, page.isStored, page.canLeave, page.rate("r0", "wall", "FAIR")))
        stored = after; problems[0].complete(null)
        assertEquals(listOf<Any?>(after, false, true, true, null), listOf(page.draft, page.isSaving, page.isStored, page.canLeave, page.failedPhoto))
    }

    @Test
    fun `a photo waits for the save that runs, also for one that fails, and the text typed during its own save comes next`() = listOf(true to true, true to false, false to true).forEach { (isStored, isPause) -> with(Run()) {
        page.ask(OpenNote("r1", "wall")); page.type("A dry stain"); pause.complete(Unit); page.addPhoto(pick)
        assertEquals(listOf(1, 0), listOf(saved.size, photos.size))
        stored = after; answers[0].complete(isStored)
        assertEquals(listOf<Any?>(listOf(pick), true), listOf(photos, page.isBusy))
        pause = CompletableDeferred(); page.type("Dry"); (if (isPause) pause else longest).complete(Unit); problems[0].complete(null)
        assertEquals(listOf<Any?>(after, !isStored, if (isStored) 2 else 1), listOf(page.draft, page.isNoteFailed, saved.size))
        if (!isStored) page.retry()
        assertEquals("Dry", saved.last().answers.single().note)
    } }

    @Test
    fun `a photo that fails holds the step but no typed text, until a second try stores it or the user gives it up`() = listOf(Step("leave") to true, OpenNote("r0", "wall") to true, OpenNote("r0", "wall") to false).forEach { (next, isGivenUp) -> with(Run()) {
        page.ask(OpenNote("r1", "wall")); page.addPhoto(pick); page.ask(next); stored = after; problems[0].complete(PhotoProblem.TOO_LARGE)
        assertEquals(listOf<Any?>(pick to PhotoProblem.TOO_LARGE, null, false, after), listOf(page.failedPhoto, page.step, page.isStored, page.draft))
        page.type("Dry"); page.ask(Step("room")); page.ask(KeepNote)
        if (isGivenUp) { answers[0].complete(false); assertEquals(listOf<Any?>(true, pick), listOf(page.isNoteFailed, page.failedPhoto?.first)); page.retry() }
        answers[saved.lastIndex].complete(true)
        assertEquals(listOf<Any?>("r1", "Dry", null, false), listOf(page.note?.roomId, page.note?.stored?.note, page.step, page.canLeave))
        if (isGivenUp) { val other = pick.copy(source = "content://photo/2"); page.addPhoto(other); problems[1].complete(PhotoProblem.NOT_READABLE); assertEquals(other to PhotoProblem.NOT_READABLE, page.failedPhoto); page.dropPhoto() } else {
            page.retryPhoto(); page.dropPhoto(); assertNotNull(page.failedPhoto); problems[1].complete(PhotoProblem.NOT_STORED)
            assertEquals(listOf<Any?>(pick to PhotoProblem.NOT_STORED, "r1"), listOf(page.failedPhoto, page.note?.roomId))
            page.retryPhoto(); problems[2].complete(null)
        }
        assertEquals(listOf<Any?>(null, next as? Step, if (next is Step) "r1" else "r0", if (isGivenUp) 2 else 3), listOf(page.failedPhoto, page.step, page.note?.roomId, photos.size))
    } }

    @Test
    fun `a failed photo names its room and its item, also when the draft is lost`() {
        assertEquals("Couldn’t save the photo for Wall in R. This file can’t be read as a photo.", before.failure(pick, PhotoProblem.NOT_READABLE))
        assertEquals("Couldn’t save the room photo in R. This photo is already used in this room.", before.failure(pick.copy(stableId = null), PhotoProblem.ALREADY_IN_ROOM))
        assertEquals("Couldn’t save the photo. The photo needs more memory than is free now.", (null as CaptureDraft?).failure(pick, PhotoProblem.TOO_LARGE))
    }

    @Test
    fun `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause`() = with(Run()) {
        fun end() = pause.also { pause = CompletableDeferred() }.complete(Unit)
        page.ask(OpenNote("r0", "wall")); page.type("Worn"); end(); page.insert(page.note!!, "Monitor")
        assertEquals(listOf<Any?>(true, "Worn. Monitor"), listOf(page.isSaving, page.note?.text))
        answers[0].complete(true); assertEquals(1, saved.size); end(); assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Worn. Monitor")), last())
        page.undoPhrase(); assertEquals(listOf<Any?>(true, "Worn"), listOf(page.isSaving, page.note?.text))
        answers[1].complete(true); assertEquals(2, saved.size); end(); assertEquals(listOf("i", "r0", ItemAnswer("wall", "GOOD", "Worn")), last())
    }

    @Test
    fun `a read without a draft can run again`() = with(Run()) {
        stored = null; page.reread()
        assertEquals(listOf(null, false, before), listOf(page.draft, page.isBusy, page.lastDraft))
        stored = after; page.reread()
        assertEquals(after, page.draft)
    }

    @Test
    fun `only an answer that core confirms counts as stored`() {
        val outcomes = listOf<() -> SaveOutcome>({ SaveOutcome.Saved }, { SaveOutcome.Rejected(SaveRejection.InvalidAnswer) }, { SaveOutcome.Unavailable }, { throw IllegalStateException("disk") })
        assertEquals(listOf(true, false, false, false), outcomes.map { core -> RoomSaver { core() }.stores(RoomSave("i", "r", listOf(ItemAnswer("wall", "FAIR", null)))) })
    }
}
