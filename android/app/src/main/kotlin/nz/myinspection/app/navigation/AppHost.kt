package nz.myinspection.app.navigation

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.myinspection.app.feature.backup.BackupScreen
import nz.myinspection.app.feature.inspection.*
import nz.myinspection.app.feature.property.PropertiesScreen
import nz.myinspection.app.feature.property.PropertiesState
import nz.myinspection.app.feature.property.PropertyCreateScreen
import nz.myinspection.app.feature.property.PropertyHubScreen
import nz.myinspection.app.feature.property.readHub
import nz.myinspection.app.feature.property.readProperties
import nz.myinspection.app.feature.property.readProperty
import nz.myinspection.app.feature.report.*
import nz.myinspection.app.feature.restore.RestoreScreen
import nz.myinspection.app.feature.schedule.SchedulePage
import nz.myinspection.app.feature.schedule.readSchedule
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStore
import nz.myinspection.app.feature.settings.media.PhotoQualityPreferenceStore
import nz.myinspection.app.feature.settings.media.PhotoQualitySettingsSection
import nz.myinspection.app.media.PhotoRuntimeStorage
import nz.myinspection.app.platform.composition.AppServices
import nz.myinspection.app.skeleton.SkeletonScreen
import nz.myinspection.app.ui.theme.FieldLedgerPrimaryButton
import nz.myinspection.core.application.TemplateCatalog

private val navigationSaver = listSaver<AppNavigation, String>(save = { it.save() }, restore = { AppNavigation.restore(it) })

/** The place of the user in each inspection, by its id. It holds ids and a scroll position, and no answer. */
private fun places(context: Context) = context.getSharedPreferences("capture_places", Context.MODE_PRIVATE)

/** The one navigation host of the app: the title and the content of the page on top (context/DESIGN.md, Bottom navigation and independent stacks). */
@Composable
fun AppHost(services: AppServices) {
    var navigation by rememberSaveable(stateSaver = navigationSaver) { mutableStateOf(AppNavigation()) }
    val pageStates = rememberSaveableStateHolder()

    /** The one way to change [navigation]: a covered page keeps its state, and a closed page loses it. */
    fun go(next: AppNavigation) {
        for (destination in TopLevelDestination.entries) {
            (navigation.pageKeys(destination) - next.pageKeys(destination).toSet()).forEach { closed -> repeat(2) { pageStates.removeState(closed) } } // the first call drops the page that shows, the second one what an earlier stop of the activity saved of it
        }
        navigation = next
    }

    BackHandler(enabled = navigation.canPop) { go(navigation.pop()) }
    val (page, id) = navigation.top
    val context = LocalContext.current.applicationContext
    val photos = remember { PhotoRuntimeStorage.from(context).photoImport(services.photoRun, PhotoQualityPreferenceStore.from(context)) }
    val reportPages = retain { ReportPages(CoroutineScope(Dispatchers.Main)) { inspection, audience -> withContext(Dispatchers.IO) { services.reportExports.make(inspection, audience) } } }
    val report: @Composable (String, Boolean, () -> Boolean, () -> Unit) -> Unit = { inspection, isSheet, isOpen, onClose ->
        ReportScreen(reportPages.of(inspection), isSheet, isOpen, { withContext(Dispatchers.IO) { readFinished(services.properties, services.history, inspection) } },
            { shown, audience -> withContext(Dispatchers.IO) { services.reportExports.verified(inspection, audience)?.let { ReportLinks(context).link(it, reportFileName(shown.title, shown.scheduledAt, audience)) } } }, onClose)
    }
    Column {
        pageStates.SaveableStateProvider(navigation.pageKeys(navigation.selected).last()) {
            Column(Modifier.weight(1f)) {
                if (page != AppPage.CAMERA_CAPTURE) Text(page.title, Modifier.padding(16.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                when (page) {
                    AppPage.PROPERTIES_ROOT -> {
                        FieldLedgerPrimaryButton({ go(navigation.push(RouteEntry(AppPage.PROPERTY_CREATE))) }, Modifier.padding(horizontal = 16.dp)) { Text("Add property") }
                        TextButton({ go(navigation.push(RouteEntry(AppPage.SKELETON))) }, Modifier.heightIn(min = 48.dp)) { Text("Open the skeleton demo") }
                        PropertiesScreen({ withContext(Dispatchers.IO) { readProperties(services.properties, services.drafts::activeDraft) } }) { go(navigation.push(RouteEntry(AppPage.PROPERTY_HUB, it))) }
                    }
                    AppPage.PROPERTY_CREATE -> PropertyCreateScreen({ withContext(Dispatchers.IO) { it.saveTo(services.properties) } }) { go(navigation.pop()) }
                    AppPage.PROPERTY_HUB -> PropertyHubScreen({ withContext(Dispatchers.IO) { readHub(services.properties, services.history, id, services.drafts::activeDraft) } },
                        { go(navigation.push(RouteEntry(AppPage.INSPECTION_SETUP, id))) }, { go(navigation.push(RouteEntry(AppPage.INSPECTION_CAPTURE, it))) }) { inspection, onClose -> ReportSheet(onClose) { isOpen -> report(inspection, true, isOpen, onClose) } }
                    AppPage.INSPECTION_SETUP -> InspectionSetupScreen({ withContext(Dispatchers.IO) { readSetup(services.properties, id, (services.templates as? TemplateCatalog.Ready)?.routineV2Id, { CaptureDefaultsStore.from(context).read() }, System.currentTimeMillis()) } },
                        { withContext(Dispatchers.IO) { it.startIn(services.drafts, tenancyId = null) } }, { go(navigation.pop()) }) { go(navigation.pop().push(RouteEntry(AppPage.INSPECTION_CAPTURE, it))) }
                    AppPage.INSPECTION_CAPTURE -> CaptureScreen({ withContext(Dispatchers.IO) { readCapture(services.captureReads, id) } }, { withContext(Dispatchers.IO) { services.roomSaver.stores(it) } },
                        { pick -> withContext(Dispatchers.IO) { photos.problem(pick) { context.contentResolver.openInputStream(Uri.parse(pick.source)) } } },
                        { item, status -> (services.templates as? TemplateCatalog.Ready)?.phrases?.suggestFor(item, status).orEmpty() },
                        { withContext(Dispatchers.IO) { CapturePlace.decode(places(context).all[id] as? String) } }, { places(context).edit().putString(id, it.encode()).apply() }, { go(navigation.push(RouteEntry(AppPage.INSPECTION_REVIEW, id))) },
                        { go(navigation.push(RouteEntry(AppPage.CAMERA_CAPTURE, "$id/${it.roomId}/${it.stableId.orEmpty()}"))) }) { go(navigation.pop()) }
                    AppPage.CAMERA_CAPTURE -> {
                        val (inspection, room, item) = id.orEmpty().split("/"); val pick = PhotoPick(room, item.ifEmpty { null }, source = "")
                        val (camera, longEdge) = remember { PhotoQualityPreferenceStore.from(context).let { PhotoRuntimeStorage.from(context).cameraPhotos(services.photoRun, it) to it.snapshotForNewPhoto().maximumLongEdgePx } }
                        CameraScreen(pick, longEdge, camera::fits, { withContext(Dispatchers.IO) { readCapture(services.captureReads, inspection) } }, { withContext(Dispatchers.IO) { camera.problem(pick, it) } }) { if (navigation.top.page == page) go(navigation.pop()) }
                    }
                    AppPage.INSPECTION_REVIEW -> InspectionReviewScreen({ withContext(Dispatchers.IO) { readCapture(services.captureReads, id) } },
                        { withContext(Dispatchers.IO) { (readProperty(services.properties, it) { null } as? PropertiesState.Loaded)?.properties?.single()?.address } }, { withContext(Dispatchers.IO) { services.finalizer.finish(id.orEmpty()) } }, { row ->
                        places(context).edit().putString(id, row.place.encode()).apply()
                        pageStates.removeState(navigation.pop().pageKeys(navigation.selected).last()) // so the page opens at the kept place and not in the room that the user left
                        go(navigation.pop())
                    }) { if (navigation.top.page == page) { places(context).edit().remove(id).apply(); go(navigation.pop().pop().push(RouteEntry(AppPage.REPORT_EXPORT, id))) } } // a second tap or Back within one frame leaves the property open
                    AppPage.REPORT_EXPORT -> report(id.orEmpty(), false, { true }) { if (navigation.top.page == page) go(navigation.pop()) }
                    AppPage.SCHEDULE_ROOT -> SchedulePage(
                        read = { withContext(Dispatchers.IO) { readSchedule(services.properties, services.history) } },
                        onOpenProperty = { go(navigation.openInProperties(RouteEntry(AppPage.PROPERTY_HUB, it))) },
                        onAddProperty = { go(navigation.openInProperties(RouteEntry(AppPage.PROPERTY_CREATE))) },
                    )
                    AppPage.SETTINGS_ROOT -> settingsPages(isDebugBuild = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0).forEach { row -> ListItem({ Text(row.title) }, Modifier.clickable(role = Role.Button) { go(navigation.push(RouteEntry(row))) }) }
                    AppPage.BACKUP_SETTINGS -> BackupScreen(services.backupRun, services.backupStatus) { go(navigation.push(RouteEntry(AppPage.RESTORE_TASK))) }
                    AppPage.RESTORE_TASK -> RestoreScreen(services.restoreRun, services.backupRun) { if (navigation.top.page == page) go(navigation.pop()) }
                    AppPage.QUALITY_SETTINGS -> PhotoQualitySettingsSection(
                        PhotoQualityPreferenceStore.from(LocalContext.current),
                        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    )
                    AppPage.SKELETON -> SkeletonScreen()
                }
            }
        }
        if (page.isBottomBarVisible) FieldLedgerNavigationBar(navigation.selected) { go(navigation.select(it)) }
    }
}
