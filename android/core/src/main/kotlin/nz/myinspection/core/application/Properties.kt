package nz.myinspection.core.application

/** How the property is lived in; the names are the two values that the property table accepts. */
enum class PropertyKind { RENTAL, OWNER_OCCUPIED }

/** One active property. [boardingHouse] sets the legal hours of its inspections. */
data class PropertySummary(val id: String, val address: String, val kind: PropertyKind, val boardingHouse: Boolean)

/** The result of [Properties.create]. */
sealed interface PropertyCreation {
    data class Created(val propertyId: String) : PropertyCreation
    /** The address is blank; nothing was written. */
    data object BlankAddress : PropertyCreation
    /** The assembly is retired; nothing was written. */
    data object Unavailable : PropertyCreation
}

/** Creates and lists the properties. Blocking: call it off the main thread. */
interface Properties {
    /** Saves a property with the trimmed [address]. Two properties can have one address. A save that fails throws, also when no transaction can start. */
    fun create(address: String, kind: PropertyKind, boardingHouse: Boolean): PropertyCreation

    /** The properties that are not deleted, by address without regard to case, then by id. */
    fun all(): List<PropertySummary>
}

private class PropertiesCommand(private val assembly: ApplicationAssembly) : Properties {
    private val queries = assembly.database.propertyQueries

    override fun create(address: String, kind: PropertyKind, boardingHouse: Boolean): PropertyCreation {
        if (address.isBlank()) return PropertyCreation.BlankAddress
        val write = assembly.gatedWrite {
            val now = assembly.clock.nowMs()
            // After a COMMIT that failed, SQLite can still be inside a transaction. BEGIN then throws, and a write without one would be lost.
            assembly.database.transactionWithResult {
                assembly.ids.next().also { queries.insert(it, address.trim(), kind.name, if (boardingHouse) 1 else 0, now, now) }
            }
        }
        return if (write is GatedWrite.Done) PropertyCreation.Created(write.value) else PropertyCreation.Unavailable
    }

    override fun all(): List<PropertySummary> = queries.selectActive().executeAsList()
        .map { PropertySummary(it.id, it.address, PropertyKind.valueOf(it.kind), it.is_boarding_house == 1L) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, PropertySummary::address).thenBy { it.id })
}

/** The property commands of this assembly. */
fun ApplicationAssembly.properties(): Properties = PropertiesCommand(this)
