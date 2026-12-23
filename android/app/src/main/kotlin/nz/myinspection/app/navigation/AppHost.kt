package nz.myinspection.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.myinspection.app.feature.property.PropertiesScreen
import nz.myinspection.app.feature.property.PropertyCreateScreen
import nz.myinspection.app.feature.property.PropertyHubScreen
import nz.myinspection.app.feature.property.readProperties
import nz.myinspection.app.feature.property.readProperty
import nz.myinspection.app.platform.composition.AppServices
import nz.myinspection.app.skeleton.SkeletonScreen
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton

private val navigationSaver = listSaver<AppNavigation, String>(save = { it.save() }, restore = { AppNavigation.restore(it) })

/** The one navigation host of the app: the title and the content of the page on top (context/DESIGN.md, Bottom navigation and independent stacks). */
@Composable
fun AppHost(services: AppServices) {
    var navigation by rememberSaveable(stateSaver = navigationSaver) { mutableStateOf(AppNavigation()) }
    val pageStates = rememberSaveableStateHolder()

    /** The one way to change [navigation]: a covered page keeps its state, and a closed page loses it. */
    fun go(next: AppNavigation) {
        for (destination in TopLevelDestination.entries) {
            (navigation.pageKeys(destination) - next.pageKeys(destination).toSet()).forEach(pageStates::removeState)
        }
        navigation = next
    }

    BackHandler(enabled = navigation.canPop) { go(navigation.pop()) }
    val (page, id) = navigation.top
    Column {
        pageStates.SaveableStateProvider(navigation.pageKeys(navigation.selected).last()) {
            Column(Modifier.weight(1f)) {
                Text(page.title, Modifier.padding(16.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                when (page) {
                    AppPage.PROPERTIES_ROOT -> {
                        FieldLedgerPrimaryButton({ go(navigation.push(RouteEntry(AppPage.PROPERTY_CREATE))) }, Modifier.padding(horizontal = 16.dp)) { Text("Add property") }
                        TextButton({ go(navigation.push(RouteEntry(AppPage.SKELETON))) }, Modifier.heightIn(min = 48.dp)) { Text("Open the skeleton demo") }
                        PropertiesScreen({ withContext(Dispatchers.IO) { readProperties(services.properties) } }) { go(navigation.push(RouteEntry(AppPage.PROPERTY_HUB, it))) }
                    }
                    AppPage.PROPERTY_CREATE -> PropertyCreateScreen({ withContext(Dispatchers.IO) { it.saveTo(services.properties) } }) { go(navigation.pop()) }
                    AppPage.PROPERTY_HUB -> PropertyHubScreen { withContext(Dispatchers.IO) { readProperty(services.properties, id) } }
                    AppPage.SCHEDULE_ROOT, AppPage.SETTINGS_ROOT -> Text("Not available in this version", Modifier.padding(horizontal = 16.dp))
                    AppPage.QUALITY_SETTINGS -> Unit
                    AppPage.SKELETON -> SkeletonScreen()
                }
            }
        }
        if (page.isBottomBarVisible) FieldLedgerNavigationBar(navigation.selected) { go(navigation.select(it)) }
    }
}
