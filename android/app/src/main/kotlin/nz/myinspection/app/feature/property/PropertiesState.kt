package nz.myinspection.app.feature.property

import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertySummary

/** What `PROPERTIES_ROOT` shows. */
sealed interface PropertiesState {
    data object Loading : PropertiesState
    data object Failed : PropertiesState
    data class Loaded(val properties: List<PropertySummary>) : PropertiesState
}

/** Reads the active properties in the order of core. Blocking: call it off the main thread. */
fun readProperties(properties: Properties): PropertiesState = try {
    PropertiesState.Loaded(properties.all())
} catch (e: Exception) {
    PropertiesState.Failed
}
