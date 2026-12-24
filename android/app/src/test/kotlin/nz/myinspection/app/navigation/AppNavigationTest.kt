package nz.myinspection.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.app.navigation.TopLevelDestination.PROPERTIES
import nz.myinspection.app.navigation.TopLevelDestination.SCHEDULE
import nz.myinspection.app.navigation.TopLevelDestination.SETTINGS

/** The stack rules of context/DESIGN.md, Bottom navigation and independent stacks. */
class AppNavigationTest {
    private val demo = RouteEntry(AppPage.SKELETON)
    private val other = RouteEntry(AppPage.SKELETON, "0190-b")

    @Test
    fun `the app starts at the root of Properties, where Back leaves the app`() {
        assertEquals(RouteEntry(AppPage.PROPERTIES_ROOT), AppNavigation().top)
        assertFalse(AppNavigation().canPop)
    }

    @Test
    fun `each destination keeps its own stack while another one is selected`() {
        val pages = mapOf(PROPERTIES to demo, SCHEDULE to other, SETTINGS to RouteEntry(AppPage.SKELETON, "0190-c"))
        val all = pages.entries.fold(AppNavigation()) { navigation, (destination, page) ->
            val root = if (destination == navigation.selected) navigation else navigation.select(destination)
            assertEquals(RouteEntry(destination.root), root.top)
            assertFalse(root.canPop)
            root.push(page)
        }
        for ((destination, page) in pages) {
            val again = all.select(if (destination == PROPERTIES) SCHEDULE else PROPERTIES).select(destination)
            assertEquals(page, again.top)
            assertTrue(again.canPop)
        }
    }

    @Test
    fun `the active destination returns to its root, and a pop shows the page below`() {
        val two = AppNavigation().push(demo).push(other)
        assertEquals(demo, two.pop().top)
        assertEquals(RouteEntry(AppPage.PROPERTIES_ROOT), two.select(PROPERTIES).top)
        assertFalse(two.select(PROPERTIES).canPop)
    }

    @Test
    fun `a second activation of the same page opens it once, and a root page is never pushed`() {
        val once = AppNavigation().push(demo).push(demo)
        assertEquals(demo, once.top)
        assertEquals(RouteEntry(AppPage.PROPERTIES_ROOT), once.pop().top)
        for (destination in TopLevelDestination.entries) assertFailsWith<IllegalArgumentException> { once.push(RouteEntry(destination.root)) }
    }

    @Test
    fun `a page that Schedule opens in Properties is alone over the list, and Schedule keeps its own stack`() {
        val opened = AppNavigation().push(demo).select(SCHEDULE).push(demo).openInProperties(other)
        assertEquals(PROPERTIES, opened.selected)
        assertEquals(other, opened.top)
        assertEquals(RouteEntry(AppPage.PROPERTIES_ROOT), opened.pop().top)
        assertEquals(demo, opened.select(SCHEDULE).top)
        assertEquals(opened, opened.openInProperties(other))
    }

    @Test
    fun `a covered page keeps its key and a closed page loses it`() {
        val one = AppNavigation().push(demo)
        val two = one.push(other)
        assertEquals(one.pageKeys(PROPERTIES), two.pageKeys(PROPERTIES).dropLast(1))
        assertEquals(3, two.pageKeys(PROPERTIES).distinct().size)
        assertEquals(4, two.push(demo).pageKeys(PROPERTIES).distinct().size) // The same page, open twice.
        val both = two.select(SETTINGS).push(demo)
        assertTrue(both.pageKeys(SETTINGS).none { it in both.pageKeys(PROPERTIES) })
        assertEquals(two.pageKeys(PROPERTIES), two.select(SETTINGS).pageKeys(PROPERTIES))
        assertEquals(one.pageKeys(PROPERTIES), two.select(SETTINGS).select(PROPERTIES).pop().pageKeys(PROPERTIES))
        assertEquals(1, two.select(PROPERTIES).pageKeys(PROPERTIES).size)
    }

    @Test
    fun `save and restore keep the selected destination, both open stacks and the id of a route`() {
        val navigation = AppNavigation().push(demo).select(SCHEDULE).push(demo).push(other)
        val restored = AppNavigation.restore(navigation.save())
        assertEquals(SCHEDULE, restored.selected)
        assertEquals(other, restored.top)
        for (destination in TopLevelDestination.entries) assertEquals(navigation.pageKeys(destination), restored.pageKeys(destination))
    }

    @Test
    fun `an unknown page drops with every page above it, and the other stack stays whole`() {
        val restored = AppNavigation.restore(listOf("SCHEDULE", "PROPERTIES SKELETON", "PROPERTIES SKELETON 0190-b",
            "SCHEDULE SKELETON 0190-b", "SCHEDULE GONE 0190-c", "SCHEDULE SKELETON"))
        assertEquals(other, restored.top)
        assertFalse(restored.pop().canPop)
        assertEquals(AppNavigation().push(demo).push(other).pageKeys(PROPERTIES), restored.pageKeys(PROPERTIES))
    }
}
