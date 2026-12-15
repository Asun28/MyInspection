package nz.myinspection.core.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.capture.CaptureTestFixtures
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The earlier inspections of compare mode: finalized, same property, scheduled before, any type and tenancy. */
class EarlierInspectionsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private lateinit var repo: InspectionRepository
    private lateinit var property: String
    private lateinit var routine: String
    private lateinit var annual: String

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        repo = InspectionRepository(db, uuid, ClockMs { CaptureTestFixtures.NOW })
        property = DbTestFixtures.insertProperty(db, uuid)
        routine = CaptureTestFixtures.insertRoutineTemplate(db, uuid)
        annual = CaptureTestFixtures.insertRoutineTemplate(db, uuid, type = "ANNUAL", version = 2)
    }

    @AfterTest fun tearDown() = driver.close()

    private fun inspection(
        type: String,
        at: Long,
        finalized: Boolean,
        propertyId: String = property,
        tenancyId: String? = null,
    ): String {
        val id = repo.createInspection(type, propertyId, tenancyId, if (type == "ANNUAL") annual else routine, at).inspectionId
        if (finalized) CaptureTestFixtures.finalize(db, id, at)
        return id
    }

    /** The current ROUTINE inspection at [at], in a tenancy whose baseline is [baseline]. */
    private fun current(at: Long, baseline: String): String =
        inspection("ROUTINE", at, finalized = false, tenancyId = CaptureTestFixtures.insertTenancy(db, uuid, property, baseline))

    @Test fun `earlier inspections are finalized, of the property, strictly before, newest first, with their relation`() {
        val oldAnnual = inspection("ANNUAL", 1_000, finalized = true)
        inspection("ROUTINE", 1_500, finalized = false)
        val previous = inspection("ROUTINE", 2_000, finalized = true)
        inspection("ROUTINE", 2_500, finalized = true, propertyId = DbTestFixtures.insertProperty(db, uuid))
        val current = current(3_000, baseline = oldAnnual)
        inspection("ROUTINE", 3_000, finalized = true)
        inspection("ROUTINE", 4_000, finalized = true)
        assertEquals(
            listOf(
                EarlierInspection(previous, "ROUTINE", 2_000, EarlierRelation.PREVIOUS),
                EarlierInspection(oldAnnual, "ANNUAL", 1_000, EarlierRelation.BASELINE),
            ),
            EarlierInspections(db).of(current),
        )
    }

    @Test fun `an earlier inspection that is neither previous nor baseline is listed in its place and reads NONE`() {
        val oldAnnual = inspection("ANNUAL", 1_000, finalized = true)
        val other = inspection("ROUTINE", 1_500, finalized = true)
        val previous = inspection("ROUTINE", 2_000, finalized = true)
        val current = current(3_000, baseline = oldAnnual)
        assertEquals(
            listOf(
                EarlierInspection(previous, "ROUTINE", 2_000, EarlierRelation.PREVIOUS),
                EarlierInspection(other, "ROUTINE", 1_500, EarlierRelation.NONE),
                EarlierInspection(oldAnnual, "ANNUAL", 1_000, EarlierRelation.BASELINE),
            ),
            EarlierInspections(db).of(current),
        )
    }

    @Test fun `an inspection that is both previous and baseline reads BASELINE`() {
        val first = inspection("ROUTINE", 1_000, finalized = true)
        val current = current(2_000, baseline = first)
        assertEquals(listOf(EarlierRelation.BASELINE), EarlierInspections(db).of(current).map { it.relation })
    }
}
