package nz.myinspection.core.application

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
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

/** The bootstrap against an installed version whose stored content_hash may differ from the packaged bytes. */
class TemplateDriftGuardTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private lateinit var assembly: ApplicationAssembly
    private val uuid = Uuid7Generator()

    private val real: Map<String, ByteArray> = listOf("routine-v1.json", "routine-v2.json", "phrases-v1.json")
        .associateWith { name -> javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() } }

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        db = MyInspectionDatabase(driver)
        assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { db }, ClockMs { NOW }, uuid)).assembly
    }
    @AfterTest fun tearDown() = driver.close()

    private fun run(bytes: Map<String, ByteArray> = real) = assembly.templates { name -> bytes[name]?.inputStream() }
    private fun count(table: String): Long =
        driver.executeQuery(null, "SELECT count(*) FROM $table", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value
    private fun counts() = listOf("template_version", "template_room_def", "check_item_def").map(::count)
    private fun routineV2Hash() = db.templateVersionQueries.selectActive().executeAsList()
        .single { it.type == "ROUTINE" && it.version == 2L }.content_hash

    @Test
    fun `a stored routine v2 with another content hash yields hash mismatch and rolls back the v1 rows of that run`() {
        DbTestFixtures.insertTemplateVersion(db, uuid, type = "ROUTINE", version = 2)
        val before = counts()
        assertEquals(TemplateCatalog.Unavailable("routine-v2.json", CatalogProblem.HASH_MISMATCH), run())
        assertEquals(before, counts())
        assertEquals(listOf(1L, 0L, 0L), counts())
    }

    @Test
    fun `equal bytes return the stored v2 id and one changed whitespace byte yields hash mismatch with the row unchanged`() {
        val first = assertIs<TemplateCatalog.Ready>(run()).routineV2Id
        val storedHash = routineV2Hash()
        assertEquals(first, assertIs<TemplateCatalog.Ready>(run()).routineV2Id)
        assertEquals(first, TemplateStore(db, uuid, ClockMs { NOW }).currentRoutineVersionId())
        val changed = real + ("routine-v2.json" to real.getValue("routine-v2.json") + ' '.code.toByte())
        assertEquals(TemplateCatalog.Unavailable("routine-v2.json", CatalogProblem.HASH_MISMATCH), run(changed))
        assertEquals(storedHash, routineV2Hash())
    }
}
