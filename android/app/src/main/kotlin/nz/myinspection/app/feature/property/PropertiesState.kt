package nz.myinspection.app.feature.property

import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.application.PropertySummary

/** What `PROPERTIES_ROOT` shows. */
sealed interface PropertiesState {
    data object Loading : PropertiesState
    data object Failed : PropertiesState
    /** [drafts] holds the ids of the properties with an active draft. */
    data class Loaded(val properties: List<PropertySummary>, val drafts: Set<String> = emptySet()) : PropertiesState
}

/** Reads the active properties: first those for which [activeDraft] gives a draft, each group in the order of core. Blocking: call it off the main thread. */
fun readProperties(properties: Properties, activeDraft: (String) -> String?): PropertiesState = try {
    val (withDraft, others) = properties.all().partition { activeDraft(it.id) != null }
    PropertiesState.Loaded(withDraft + others, withDraft.map { it.id }.toSet())
} catch (e: Exception) {
    PropertiesState.Failed
}

/** Reads the one property [id] of a route. An id that core does not list is a failed read. Blocking: call it off the main thread. */
fun readProperty(properties: Properties, id: String?, activeDraft: (String) -> String?): PropertiesState {
    val found = (readProperties(properties) { null } as? PropertiesState.Loaded)?.properties?.find { it.id == id }
    return if (found == null) PropertiesState.Failed else PropertiesState.Loaded(listOf(found))
}

/** The occupancy as the list and the page of a property show it. */
val PropertySummary.kindLabel: String get() = if (kind == PropertyKind.RENTAL) "Rental" else "Owner-occupied"
