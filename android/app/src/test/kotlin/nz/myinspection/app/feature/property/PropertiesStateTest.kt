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
        assertEquals<PropertiesState>(PropertiesState.Loaded(summaries), readProperties(store { summaries }) { null })
        assertEquals<PropertiesState>(PropertiesState.Loaded(emptyList()), readProperties(store { emptyList() }) { null })
    }

    @Test
    fun `the properties with an active draft come first, and each group keeps the order of core`() {
        val (none, late, early) = listOf("a", "c", "b").map { PropertySummary(it, "$it Street", PropertyKind.RENTAL, boardingHouse = false) }
        val read = readProperties(store { listOf(none, late, early) }) { id -> "draft of $id".takeIf { id != "a" } }
        assertEquals<PropertiesState>(PropertiesState.Loaded(listOf(late, early, none), drafts = mapOf("c" to "draft of c", "b" to "draft of b")), read)
    }

    @Test
    fun `a route reads its own property with its draft, and an unknown id or a failed read is a failure`() {
        val records = listOf("a", "b").map { PropertySummary(it, "$it Street", PropertyKind.OWNER_OCCUPIED, boardingHouse = true) }
        assertEquals<PropertiesState>(PropertiesState.Loaded(listOf(records[1]), mapOf("b" to "draft of b")), readProperty(store { records }, "b") { id -> "draft of $id" })
        assertEquals<PropertiesState>(PropertiesState.Loaded(listOf(records[1])), readProperty(store { records }, "b") { id -> "draft".takeIf { id == "a" } })
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperty(store { records }, "c") { null })
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperty(store { throw IllegalStateException("disk") }, "b") { null })
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperty(store { records }, "b") { throw IllegalStateException("disk") })
    }

    @Test
    fun `each kind has its own word`() {
        val kinds = listOf(PropertyKind.RENTAL, PropertyKind.OWNER_OCCUPIED).map { PropertySummary("a", "a Street", it, boardingHouse = false) }
        assertEquals(listOf("Rental", "Owner-occupied"), kinds.map { it.kindLabel })
    }

    @Test
    fun `a failed read is not an empty list`() {
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperties(store { throw IllegalStateException("disk") }) { null })
    }

    @Test
    fun `a failed read of a draft is not a property without a draft`() {
        val records = listOf(PropertySummary("a", "a Street", PropertyKind.RENTAL, boardingHouse = false))
        assertEquals<PropertiesState>(PropertiesState.Failed, readProperties(store { records }) { throw IllegalStateException("disk") })
    }
}
