package nz.myinspection.app.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The pages that show the navigation bar, and the symbol of each destination. */
class FieldLedgerNavigationBarTest {
    private fun shape(symbol: ImageVector) = symbol.root.single() as VectorPath

    @Test
    fun `the root pages and the page of a property show the bar, and Add property and the skeleton page do not`() {
        assertEquals(listOf("Properties", "Schedule", "Settings"), TopLevelDestination.entries.map { it.root.title })
        assertEquals(TopLevelDestination.entries.map { it.root } + AppPage.PROPERTY_HUB, AppPage.entries.filter { it.isBottomBarVisible })
        assertFalse(AppPage.PROPERTY_CREATE.isBottomBarVisible)
    }

    @Test
    fun `the page of the photo quality has its title and shows no bar`() {
        assertEquals("Photo quality", AppPage.QUALITY_SETTINGS.title)
        assertFalse(AppPage.QUALITY_SETTINGS.isBottomBarVisible)
    }

    @Test
    fun `Settings opens the page Backup without a bar, and only in a debug build`() {
        assertEquals("Backup", AppPage.BACKUP_SETTINGS.title); assertFalse(AppPage.BACKUP_SETTINGS.isBottomBarVisible)
        assertEquals("Restore", AppPage.RESTORE_TASK.title); assertFalse(AppPage.RESTORE_TASK.isBottomBarVisible)
        assertEquals(listOf(AppPage.BACKUP_SETTINGS, AppPage.QUALITY_SETTINGS), settingsPages(isDebugBuild = true))
        assertEquals(listOf(AppPage.QUALITY_SETTINGS), settingsPages(isDebugBuild = false))
    }

    @Test
    fun `the selected symbol is filled, and the other form is the outline of the same path`() {
        for (destination in TopLevelDestination.entries) {
            val filled = shape(destination.symbol(isFilled = true))
            val outlined = shape(destination.symbol(isFilled = false))
            assertEquals(filled.pathData, outlined.pathData)
            assertNotNull(filled.fill); assertNull(filled.stroke)
            assertNull(outlined.fill); assertNotNull(outlined.stroke)
        }
    }

    @Test
    fun `the three destinations have three different symbols`() {
        assertEquals(3, TopLevelDestination.entries.map { shape(it.symbol(isFilled = true)).pathData }.distinct().size)
    }
}
