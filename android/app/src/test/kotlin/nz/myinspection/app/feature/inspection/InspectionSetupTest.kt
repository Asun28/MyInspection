package nz.myinspection.app.feature.inspection

import java.lang.reflect.Proxy
import kotlin.test.*
import kotlinx.coroutines.*
import nz.myinspection.core.application.*
import nz.myinspection.core.capture.ItemPhotoPolicy.*
import nz.myinspection.core.defaults.*

/** The setup of an inspection: what the page reads, what it starts, and that it starts once. */
class InspectionSetupTest {
    private val setup = InspectionSetup("b", "b Street", isRental = true, "routine", scheduledAt = 7, defaultPolicy = ADVERSE_ONLY, photoPolicy = ADVERSE_ONLY)
    private val stored = DefaultsRead.Loaded(CaptureDefaults(photoPolicy = ADVERSE_ONLY))
    private val calls = mutableListOf<List<Any?>>()

    @BeforeTest fun setUp() = calls.clear() // one instance runs every test

    private inline fun <reified T> fake(noinline answer: (String) -> Any) = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(T::class.java)) { _, method, args ->
        calls += listOf(method.name, *args.orEmpty())
        answer(method.name)
    } as T

    private fun drafts(start: () -> DraftStart) = fake<Drafts> { if (it == "start") start() else "active" }

    private fun read(id: String, template: String? = "routine", defaults: DefaultsRead = stored) = readSetup(fake {
        listOf(PropertySummary("a", "a Street", PropertyKind.OWNER_OCCUPIED, false), PropertySummary("b", "b Street", PropertyKind.RENTAL, false))
    }, id, template, { defaults }, now = 7)

    @Test
    fun `the setup holds its own property, the template, the time and the stored photo choice`() {
        assertEquals(setup, read("b"))
        assertEquals(InspectionSetup("a", "a Street", isRental = false, "routine", scheduledAt = 7, defaultPolicy = ADVERSE_ONLY, photoPolicy = ADVERSE_ONLY), read("a"))
    }

    @Test
    fun `an unknown property, a missing template and a failed read give no setup`() {
        assertNull(read("c"))
        assertNull(read("b", template = null))
        assertNull(read("b", defaults = DefaultsRead.Failed))
        assertNull(readSetup(fake { throw IllegalStateException("disk") }, "b", "routine", { stored }, now = 7))
    }

    @Test
    fun `a start passes the choices on and opens the new draft or the one that exists, and a failure opens nothing`() {
        assertEquals("new", setup.copy(photoPolicy = EVERY_RATED_ITEM).startIn(drafts { DraftStart.Started("new") }, "tenancy"))
        assertEquals(listOf<List<Any?>>(listOf("start", "ROUTINE", "b", "tenancy", "routine", 7L, EVERY_RATED_ITEM)), calls)
        assertEquals("active", setup.startIn(drafts { DraftStart.Exists }, tenancyId = null))
        assertEquals(listOf<List<Any?>>(listOf("start", "ROUTINE", "b", null, "routine", 7L, ADVERSE_ONLY), listOf("activeDraft", "b")), calls.drop(1))
        assertNull(setup.startIn(drafts { DraftStart.Unavailable }, null))
        assertNull(setup.startIn(drafts { throw IllegalStateException("disk") }, null))
    }

    @Test
    fun `one start runs at a time, a failed or thrown one counts and can run again, a cancelled one does not count, and an opened draft ends it`() {
        val answers = List(3) { CompletableDeferred<String?>() }
        val started = mutableListOf<InspectionSetup>()
        val start = InspectionStart(CoroutineScope(Dispatchers.Unconfined)) { started += it; answers[started.size - 1].await() }
        repeat(2) { start.run(setup) }
        assertEquals(listOf(true, 1), listOf(start.isRunning, started.size))
        answers[0].complete(null)
        assertEquals(listOf(false, 1, null), listOf(start.isRunning, start.failures, start.inspectionId))
        start.run(setup)
        answers[1].completeExceptionally(IllegalStateException("disk"))
        start.run(setup)
        answers[2].complete("new")
        start.run(setup)
        assertEquals(listOf(false, 2, "new", 3), listOf(start.isRunning, start.failures, start.inspectionId, started.size))
        val cancelled = CoroutineScope(Dispatchers.Unconfined).let { page -> InspectionStart(page) { awaitCancellation() }.also { it.run(setup); page.cancel() } }
        assertEquals(listOf(false, 0), listOf(cancelled.isRunning, cancelled.failures))
    }
}
