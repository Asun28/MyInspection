package nz.myinspection.core.media

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.DbTestFixtures
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator

/**
 * The recorder discards a new asset only when its path belongs to the property of the target room.
 * A plan path of another property names a file that this ingest does not own, so the recorder keeps it
 * and reports the compensation as failed.
 */
class PhotoDiscardOwnerTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: MyInspectionDatabase
    private lateinit var uuid: Uuid7Generator
    private lateinit var recorder: PhotoAssociationRecorder
    private val discardCalls = mutableListOf<String>()
    private val discardOk = NewAssetDiscard { relPath -> discardCalls.add(relPath); true }
    private var nextTemplateVersion = 0L

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        database = MyInspectionDatabase(driver)
        uuid = Uuid7Generator()
        recorder = PhotoAssociationRecorder(database, ClockMs { DbTestFixtures.NOW })
        discardCalls.clear()
        nextTemplateVersion = 0
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private data class Fixture(val propertyId: String, val inspectionId: String, val roomInstanceId: String)

    private fun draftFixture(roomKey: String): Fixture {
        val propertyId = DbTestFixtures.insertProperty(database, uuid)
        val templateVersionId = DbTestFixtures.insertTemplateVersion(database, uuid, version = ++nextTemplateVersion)
        val inspectionId = DbTestFixtures.insertDraftInspection(database, uuid, propertyId, templateVersionId)
        return Fixture(propertyId, inspectionId, DbTestFixtures.insertRoomInstance(database, uuid, inspectionId, roomKey = roomKey))
    }

    private fun planFor(owner: Fixture, photoId: String, hash: String) =
        PhotoIngestPlan.WriteNewAsset(MediaPaths.photoRelPath(owner.propertyId, owner.inspectionId, photoId), hash)

    @Test
    fun `a guard rejection never discards a new asset whose path belongs to another property`() {
        val target = draftFixture("BEDROOM")
        val other = draftFixture("KITCHEN")
        database.inspectionQueries.finalizeIfDraft(
            finalized_at = DbTestFixtures.NOW + 1, data_hash = "h", updated_at = DbTestFixtures.NOW + 1, id = target.inspectionId,
        )
        val photoId = uuid.next()
        val plan = planFor(other, photoId, "hash-a")

        val result = recorder.record(plan, photoId, PhotoTarget(target.roomInstanceId), PhotoSource.CAMERA, null, discardOk)

        assertEquals(emptyList(), discardCalls, "the path belongs to another property, so this ingest must not delete it")
        assertEquals(PhotoAssociationResult.RejectedByGuard(plan.relPath, orphanedFileRemains = true), result)
        assertNull(database.photoQueries.selectById(photoId).executeAsOneOrNull())
    }

    @Test
    fun `a failed insert never discards a new asset whose path belongs to another property`() {
        val target = draftFixture("BEDROOM")
        val other = draftFixture("KITCHEN")
        val photoId = uuid.next()
        recorder.record(planFor(target, photoId, "hash-a"), photoId, PhotoTarget(target.roomInstanceId), PhotoSource.CAMERA, null, discardOk)
        val plan = planFor(other, photoId, "hash-b")

        val thrown = assertFailsWith<Exception> {
            recorder.record(plan, photoId, PhotoTarget(target.roomInstanceId), PhotoSource.CAMERA, null, discardOk)
        }

        assertEquals(emptyList(), discardCalls, "the path belongs to another property, so this ingest must not delete it")
        val suppressed = assertIs<IllegalStateException>(thrown.suppressed.single())
        assertEquals("compensation failed, ${plan.relPath} is now untracked", suppressed.message)
    }
}
