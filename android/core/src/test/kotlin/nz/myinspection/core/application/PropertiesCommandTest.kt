package nz.myinspection.core.application

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.*

/** The property commands of the assembly on real SQLite, through the gate. */
class PropertiesCommandTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var assembly: ApplicationAssembly
    private val properties get() = assembly.properties()

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(),
            { MyInspectionDatabase(driver) }, ClockMs { NOW }, Uuid7Generator())).assembly
    }

    @AfterTest fun tearDown() = driver.close()

    private fun created(address: String, kind: PropertyKind, boardingHouse: Boolean) =
        assertIs<PropertyCreation.Created>(properties.create(address, kind, boardingHouse)).propertyId

    @Test fun `a rental boarding house and an owner-occupied home read back, stored at the time of the clock`() {
        val rental = created(" \t2 Test Street\n", PropertyKind.RENTAL, boardingHouse = true)
        val home = created("1 Test Street", PropertyKind.OWNER_OCCUPIED, boardingHouse = false)
        assertEquals(listOf(PropertySummary(home, "1 Test Street", PropertyKind.OWNER_OCCUPIED, false),
            PropertySummary(rental, "2 Test Street", PropertyKind.RENTAL, true)), properties.all())
        val row = assembly.database.propertyQueries.selectActiveById(rental).executeAsOne()
        assertEquals(listOf(NOW, NOW), listOf(row.created_at, row.updated_at))
    }

    @Test fun `the list ignores case, orders equal addresses by id, and leaves out a deleted property`() {
        val b = created("B Street", PropertyKind.RENTAL, boardingHouse = false)
        // The upper-case address has the later id and is inserted first, so neither case nor insertion gives this order.
        for ((id, address) in listOf("id-2" to "A Street", "id-1" to "a Street", "id-0" to "a Street"))
            assembly.database.propertyQueries.insert(id, address, "RENTAL", 0, NOW, NOW)
        driver.execute(null, "UPDATE property SET deleted_at = $NOW WHERE id = 'id-0'", 0)
        assertEquals(listOf("id-1", "id-2", b), properties.all().map { it.id })
    }

    @Test fun `a blank address and a retired assembly write nothing`() {
        for (blank in listOf("", " \t\n"))
            assertEquals(PropertyCreation.BlankAddress, properties.create(blank, PropertyKind.RENTAL, false))
        assembly.retire()
        assertEquals(PropertyCreation.Unavailable, properties.create("1 Test Street", PropertyKind.RENTAL, false))
        assertEquals(emptyList(), properties.all())
    }

    @Test fun `while SQLite is still inside a transaction, a property is not created and not written`() {
        driver.execute(null, "BEGIN IMMEDIATE", 0) // as after a COMMIT that failed: SQLite is inside, and the driver has no transaction
        assertContains(assertFails { properties.create("1 Test Street", PropertyKind.RENTAL, false) }.message.orEmpty(), "within a transaction")
        assertEquals(emptyList(), properties.all())
    }
}
