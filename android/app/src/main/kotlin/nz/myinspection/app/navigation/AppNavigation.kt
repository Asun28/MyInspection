package nz.myinspection.app.navigation

/** The pages that the host can open. context/DESIGN.md, Page inventory, declares each one except SKELETON. */
enum class AppPage(val title: String, val isBottomBarVisible: Boolean = false) {
    PROPERTIES_ROOT("Properties", isBottomBarVisible = true),
    SCHEDULE_ROOT("Schedule", isBottomBarVisible = true),
    SETTINGS_ROOT("Settings", isBottomBarVisible = true),
    PROPERTY_CREATE("Add property"),
    PROPERTY_HUB("Property", isBottomBarVisible = true),
    INSPECTION_SETUP("New inspection"),
    INSPECTION_CAPTURE("Inspection"),
    /** The id is `inspection/room/item`, with an empty item for the photo of the room. The page shows its target and not this title. */
    CAMERA_CAPTURE("Camera"),
    INSPECTION_REVIEW("Review"),
    REPORT_EXPORT("Report"),
    BACKUP_SETTINGS("Backup"),
    RESTORE_TASK("", isBottomBarVisible = true),
    QUALITY_SETTINGS("Photo quality"),
    /** The walking skeleton, until the item card of issue #706 replaces it. */
    SKELETON("Skeleton demo"),
}

/** The pages that Settings opens, in the order of its rows. No release shows the page Backup before a restore works in the app (plans/backup-page.md, point 1). */
fun settingsPages(isDebugBuild: Boolean): List<AppPage> = listOfNotNull(AppPage.BACKUP_SETTINGS.takeIf { isDebugBuild }, AppPage.QUALITY_SETTINGS)

/** The three top-level destinations, each with its own stack over its root page. */
enum class TopLevelDestination(val root: AppPage) {
    PROPERTIES(AppPage.PROPERTIES_ROOT),
    SCHEDULE(AppPage.SCHEDULE_ROOT),
    SETTINGS(AppPage.SETTINGS_ROOT),
}

/** One open page, and the id of the property or inspection that its route names. */
data class RouteEntry(val page: AppPage, val id: String? = null)

/** The selected destination and the pages open over each root (context/DESIGN.md, Bottom navigation and independent stacks). */
data class AppNavigation(
    val selected: TopLevelDestination = TopLevelDestination.PROPERTIES,
    private val stacks: Map<TopLevelDestination, List<RouteEntry>> = emptyMap(),
) {
    private val open: List<RouteEntry> get() = stacks[selected].orEmpty()
    val top: RouteEntry get() = open.lastOrNull() ?: RouteEntry(selected.root)
    /** False at a root, where system Back leaves the app. */
    val canPop: Boolean get() = open.isNotEmpty()

    /** An inactive destination shows its last page again; the active one returns to its root. */
    fun select(destination: TopLevelDestination): AppNavigation =
        if (destination == selected) withOpen(emptyList()) else copy(selected = destination)

    /** Opens [entry], which is no root page. A second activation for the page on top changes nothing. */
    fun push(entry: RouteEntry): AppNavigation {
        require(TopLevelDestination.entries.none { it.root == entry.page }) { "a root page opens through select: ${entry.page}" }
        return if (entry == top) this else withOpen(open + entry)
    }

    fun pop(): AppNavigation = withOpen(open.dropLast(1))

    /** Selects Properties with [entry] as the one page over its root. The other stacks stay. */
    fun openInProperties(entry: RouteEntry): AppNavigation =
        copy(selected = TopLevelDestination.PROPERTIES).withOpen(emptyList()).push(entry)

    /** One key for each open page of the stack, its root first. A key that is gone names a closed page. */
    fun pageKeys(destination: TopLevelDestination): List<String> =
        (listOf(RouteEntry(destination.root)) + stacks[destination].orEmpty()).mapIndexed { i, e -> "$destination $i ${e.page} ${e.id}" }

    /** The form that outlives the process: the destination, then `destination page id` for each open page. */
    fun save(): List<String> = listOf(selected.name) +
        stacks.flatMap { (destination, open) -> open.map { listOfNotNull(destination.name, it.page.name, it.id).joinToString(" ") } }

    private fun withOpen(entries: List<RouteEntry>) = copy(stacks = stacks + (selected to entries))

    companion object {
        /** A page that no longer exists drops with every page above it in its stack. */
        fun restore(saved: List<String>): AppNavigation {
            val stacks = saved.drop(1).map { it.split(" ") }.groupBy({ TopLevelDestination.valueOf(it[0]) }) { route ->
                AppPage.entries.find { it.name == route[1] }?.let { RouteEntry(it, route.getOrNull(2)) }
            }
            return AppNavigation(TopLevelDestination.valueOf(saved[0]), stacks.mapValues { (_, open) -> open.takeWhile { it != null }.filterNotNull() })
        }
    }
}
