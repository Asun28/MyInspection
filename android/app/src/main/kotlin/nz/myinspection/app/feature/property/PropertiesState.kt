package nz.myinspection.app.feature.property

import nz.myinspection.core.application.History
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.application.PropertySummary
import nz.myinspection.core.history.PastInspection

/** What `PROPERTIES_ROOT` shows. */
sealed interface PropertiesState {
    data object Loading : PropertiesState
    data object Failed : PropertiesState
    /** [drafts] holds the id of the active draft for the id of each property that has one. [past] is set only by [readHub]. */
    data class Loaded(val properties: List<PropertySummary>, val drafts: Map<String, String> = emptyMap(), val past: List<PastInspection> = emptyList()) : PropertiesState
}

/** Reads the active properties: first those for which [activeDraft] gives a draft, each group in the order of core. Blocking: call it off the main thread. */
fun readProperties(properties: Properties, activeDraft: (String) -> String?): PropertiesState = try {
    val all = properties.all()
    val drafts = all.mapNotNull { property -> activeDraft(property.id)?.let { property.id to it } }.toMap()
    PropertiesState.Loaded(all.sortedBy { it.id !in drafts }, drafts)
} catch (e: Exception) {
    PropertiesState.Failed
}

/** Reads the one property [id] of a route. An id that core does not list is a failed read. Blocking: call it off the main thread. */
fun readProperty(properties: Properties, id: String?, activeDraft: (String) -> String?): PropertiesState =
    readProperties(object : Properties by properties { override fun all() = listOf(properties.all().single { it.id == id }) }, activeDraft)

/** [readProperty] with the finished inspections of the property, in the order of core: the newest first. Blocking: call it off the main thread. */
fun readHub(properties: Properties, history: History, id: String?, activeDraft: (String) -> String?): PropertiesState = try {
    val read = readProperty(properties, id, activeDraft)
    if (read is PropertiesState.Loaded) read.copy(past = history.pastInspections(read.properties.single().id)) else read
} catch (e: Exception) {
    PropertiesState.Failed
}

/** The occupancy as the list and the page of a property show it. */
val PropertySummary.kindLabel: String get() = if (kind == PropertyKind.RENTAL) "Rental" else "Owner-occupied"
