package nz.myinspection.app.feature.settings.defaults

import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.defaults.*

/** The page `Defaults`: its settings with their words, and when a choice is stored. */
class DefaultsPageTest {
    private val first = CaptureDefaults(); private val other = CaptureDefaults("ANNUAL", ItemPhotoPolicy.ADVERSE_ONLY, false, true, CompareLayout.STACKED, DefaultDeliveryMethod.LETTER, DefaultReportFormat.HTML)

    /** [memory] is what a read gives: Android keeps the values of a failed commit there. A test completes each write, and with a failed one also the write after it. A step that goes on waits in [queue], as on the main thread. */
    private inner class Store(var memory: CaptureDefaults? = first) {
        val writes = mutableListOf<CaptureDefaults>(); val answers = mutableListOf<CompletableDeferred<Boolean>>(); var reading = CompletableDeferred(Unit)
        private val queue = ArrayDeque<Runnable>(); fun settle() { while (queue.isNotEmpty()) queue.removeFirst().run() }
        val page = DefaultsPage(CoroutineScope(java.util.concurrent.Executor { queue += it }.asCoroutineDispatcher()), { reading.await(); memory?.let(DefaultsRead::Loaded) ?: DefaultsRead.Failed }) { writes += it; memory = it; CompletableDeferred<Boolean>().also(answers::add).await() }
        fun choose(title: String, words: String) = page.choose(DEFAULTS_ROWS.single { it.title == title }.choices.single { it.words == words })
        fun answer(isStored: Boolean) { answers.last().complete(isStored); settle(); if (!isStored) { answers.last().complete(true); settle() } }
    }

    @Test fun `the page holds the settings of the registry in their groups, and shows the stored choice of each`() {
        assertEquals(listOf("Inspection|Inspection type|RADIO_GROUP|Routine, Ingoing, Exit, Annual", "Capture|Photo for|SEGMENTED|Every item, Issues only", "Capture|Rate OK on photo|SWITCH|on, off",
            "Compare|Start with compare|SWITCH|on, off", "Compare|Layout|SEGMENTED|Side by side, Stacked",
            "Notice|Delivery method|RADIO_GROUP|Ask each time, Text message (SMS), Email, Letter", "Report|Report format|SEGMENTED|PDF, HTML"),
            DEFAULTS_ROWS.map { row -> listOf(row.group, row.title, row.control, row.choices.joinToString { it.words }).joinToString("|") })
        fun chosen(now: CaptureDefaults) = DEFAULTS_ROWS.map { row -> row.choices.filter { it.isChosen(now) }.joinToString { it.words } }
        assertEquals(listOf(listOf("Routine", "Every item", "on", "off", "Side by side", "Ask each time", "PDF"), listOf("Annual", "Issues only", "off", "on", "Stacked", "Letter", "HTML")), listOf(first, other).map(::chosen))
    }

    @Test fun `each choice changes its own setting and no other`() = assertEquals(listOf(
        listOf("ROUTINE", "INGOING", "EXIT", "ANNUAL").map { other.copy(inspectionType = it) }, listOf(other.copy(photoPolicy = first.photoPolicy), other), listOf(other.copy(rateOkOnPhoto = true), other),
        listOf(other, other.copy(startWithCompare = false)), listOf(other.copy(compareLayout = first.compareLayout), other),
        listOf("ASK_EACH_TIME", "SMS", "EMAIL", "LETTER").map { other.copy(deliveryMethod = DefaultDeliveryMethod.valueOf(it)) }, listOf(other.copy(reportFormat = first.reportFormat), other),
    ), DEFAULTS_ROWS.map { row -> row.choices.map { it.pick(other) } })

    @Test fun `a choice shows and is stored at once, one at a time, and a chosen one is not stored again`() = Store().run {
        choose("Photo for", "Every item"); choose("Photo for", "Issues only"); choose("Layout", "Stacked"); val one = first.copy(photoPolicy = ItemPhotoPolicy.ADVERSE_ONLY)
        assertEquals(listOf<Any?>(one, listOf(one), true), listOf(page.shown, writes, page.isBusy))
        answer(true); choose("Layout", "Stacked"); answer(true); val two = one.copy(compareLayout = CompareLayout.STACKED)
        assertEquals(listOf<Any?>(two, listOf(one, two), false, false), listOf(page.shown, writes, page.isBusy, page.canRetry))
    }

    @Test fun `a failed write gives the control and the store their old value, and Try again stores the choice`() = Store().run {
        choose("Rate OK on photo", "off"); answer(false); assertEquals(listOf<Any?>(first, first, true), listOf(page.shown, memory, page.canRetry))
        page.retry(); val chosen = first.copy(rateOkOnPhoto = false); assertEquals(listOf<Any?>(chosen, listOf(chosen, first, chosen), false), listOf(page.shown, writes, page.canRetry))
        answer(true); page.retry(); assertEquals(listOf<Any?>(chosen, 3, false), listOf(page.shown, writes.size, page.canRetry))
    }

    @Test fun `a failed read shows and stores nothing, and Try again reads`() = Store(null).run {
        choose("Layout", "Stacked"); assertEquals(listOf<Any?>(null, 0, true), listOf(page.shown, writes.size, page.canRetry))
        reading = CompletableDeferred(); page.retry(); memory = other; page.close(); assertEquals(listOf(false, true), listOf(page.canRetry, page.isClosed)); reading.complete(Unit); settle(); assertEquals(listOf<Any?>(other, 0, false), listOf(page.shown, writes.size, page.canRetry))
    }

    @Test fun `Back waits for a write, and a failed write keeps the page`() = listOf(true, false).forEach { isStored -> Store().run {
        choose("Layout", "Stacked"); page.close(); assertFalse(page.isClosed); answer(isStored); assertEquals(isStored, page.isClosed)
        if (!isStored) { page.retry(); answer(true); assertFalse(page.isClosed); choose("Layout", "Side by side")
            answers.last().complete(false); settle(); page.close(); answers.last().complete(false); settle() // Back during the write back, which fails too
            assertEquals(listOf<Any?>(false, memory), listOf(page.isClosed, page.shown)); page.close(); assertTrue(page.isClosed) }
    } }
}
