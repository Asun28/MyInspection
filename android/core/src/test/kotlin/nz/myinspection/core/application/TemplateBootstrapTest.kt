package nz.myinspection.core.application

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.DbTestFixtures.NOW
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.template.TemplateStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The template bootstrap through the assembly, with the real data/templates bytes on an in-memory database. */
class TemplateBootstrapTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var assembly: ApplicationAssembly
    private lateinit var store: TemplateStore
    private val uuid = Uuid7Generator()

    private val real: Map<String, ByteArray> = listOf("routine-v1.json", "routine-v2.json", "phrases-v1.json")
        .associateWith { name -> javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() } }

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { db }, ClockMs { NOW }, uuid)).assembly
        store = TemplateStore(db, uuid, ClockMs { NOW })
    }
    @AfterTest fun tearDown() = driver.close()

    private fun run(bytes: Map<String, ByteArray> = real) = assembly.templates { name -> bytes[name]?.inputStream() }
    private fun count(table: String): Long =
        driver.executeQuery(null, "SELECT count(*) FROM $table", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value
    private fun counts() = listOf("template_version", "template_room_def", "check_item_def").map(::count)

    @Test
    fun `an empty database gets routine v1 and v2 with v2 current, v1 readable and the phrase library`() {
        val ready = assertIs<TemplateCatalog.Ready>(run())
        assertEquals(store.currentRoutineVersionId(), ready.routineV2Id)
        val items = db.templateVersionQueries.selectActive().executeAsList()
            .associate { (it.type to it.version) to store.read(it.id)!!.items.size }
        assertEquals(mapOf(("ROUTINE" to 1L) to 83, ("ROUTINE" to 2L) to 92), items)
        assertEquals(66, ready.phrases.library.phrases.size)
        val propertyId = DbTestFixtures.insertProperty(db, uuid)
        val created = InspectionRepository(db, uuid, ClockMs { NOW }).createInspection("ROUTINE", propertyId, null, ready.routineV2Id, NOW)
        assertEquals(ready.routineV2Id, db.inspectionQueries.selectById(created.inspectionId).executeAsOne().template_version_id)
    }

    @Test
    fun `a second run after a routine v3 row is inserted returns v2 again and adds no template row`() {
        val first = assertIs<TemplateCatalog.Ready>(run()).routineV2Id
        DbTestFixtures.insertTemplateVersion(db, uuid, type = "ROUTINE", version = 3)
        val before = counts()
        assertEquals(first, assertIs<TemplateCatalog.Ready>(run()).routineV2Id)
        assertEquals(before, counts())
    }

    @Test
    fun `a reader failure returns unavailable with no version id on an empty and on an installed database`() {
        assertEquals(TemplateCatalog.Unavailable("routine-v2.json", CatalogProblem.MISSING), run(real - "routine-v2.json"))
        val v1 = real.getValue("routine-v1.json")
        assertEquals(TemplateCatalog.Unavailable("routine-v2.json", CatalogProblem.WRONG_VERSION), run(real + ("routine-v2.json" to v1)))
        assertEquals(TemplateCatalog.Unavailable("routine-v1.json", CatalogProblem.INVALID), run(real + ("routine-v1.json" to byteArrayOf(-1))))
        assertEquals(0L, count("template_version"))
        assertNull(store.currentRoutineVersionId())
        assertIs<TemplateCatalog.Ready>(run())
        val installed = counts()
        assertEquals(TemplateCatalog.Unavailable("phrases-v1.json", CatalogProblem.MISSING), run(real - "phrases-v1.json"))
        assertEquals(installed, counts())
    }

    @Test
    fun `a retired assembly returns maintenance and writes no row`() {
        assembly.retire()
        assertEquals(TemplateCatalog.Unavailable(null, CatalogProblem.MAINTENANCE), run())
        assertEquals(TemplateCatalog.Unavailable(null, CatalogProblem.MAINTENANCE), run(real - "routine-v2.json"))
        assertEquals(listOf(0L, 0L, 0L), counts())
    }
}
