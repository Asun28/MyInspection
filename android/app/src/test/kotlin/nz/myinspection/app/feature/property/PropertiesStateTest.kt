package nz.myinspection.app.feature.property

import kotlin.test.Test
import kotlin.test.assertEquals
import nz.myinspection.core.application.Properties
import nz.myinspection.core.application.PropertyKind
import nz.myinspection.core.application.PropertySummary

/** The read of the property list. */
class PropertiesStateTest {
    private fun store(read: () -> List<PropertySummary>) = object : Properties {
        override fun create(address: String, kind: PropertyKind, boardingHouse: Boolean) = error("the list creates nothing")
        override fun all() = read()
    }

    @Test
    fun `the list keeps the order of core, and no property is a loaded empty list`() {
        val summaries = listOf("b", "a").map { PropertySummary(it, "$it Street", PropertyKind.RENTAL, boardingHouse = false) }
        assertEquals<PropertiesState>(PropertiesState.Loaded(summaries), readProperties(store { summaries }))
        assertEquals<PropertiesState>(PropertiesState.Loaded(emptyList()), readProperties(store { emptyList() }))
    }

    @Test
    fun `a failed read is not an empty list`() {
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperties(store { throw IllegalStateException("disk") }))
    }
}
