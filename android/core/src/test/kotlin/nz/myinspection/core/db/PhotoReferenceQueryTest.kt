package nz.myinspection.core.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The path queries of Photo.sq on real SQLite (issue #621 and the full backup): an active row names its path, whatever its parents. */
class PhotoReferenceQueryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: MyInspectionDatabase
    private val uuid = Uuid7Generator()
    private var version = 0L

    @BeforeTest fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { MyInspectionDatabase.Schema.create(it) }
        db = MyInspectionDatabase(driver)
        version = 0
    }

    @AfterTest fun tearDown() = driver.close()

    /** A photo at [relPath] in the one room of a new DRAFT; returns the inspection, room and photo ids. */
    private fun photo(relPath: String, hash: String = "h-$relPath"): Triple<String, String, String> {
        val template = DbTestFixtures.insertTemplateVersion(db, uuid, version = ++version)
        val inspection = DbTestFixtures.insertDraftInspection(db, uuid, DbTestFixtures.insertProperty(db, uuid), template)
        val room = DbTestFixtures.insertRoomInstance(db, uuid, inspection)
        val id = uuid.next()
        assertEquals(1L, db.photoQueries.insert(id, null, room, relPath, hash, null, "CAMERA", 0, NOW, NOW).value)
        return Triple(inspection, room, id)
    }

    private fun referenced(relPath: String) = db.photoQueries.hasActiveReferenceToRelPath(relPath).executeAsOne()

    @Test fun `an active row names its exact path until every row that names it is removed`() {
        val a = photo("photos/p/i/a.jpg", "h-a").third
        val b = photo("photos/p/i/a.jpg", "h-b").third
        assertEquals(listOf(true, false, false), listOf("photos/p/i/a.jpg", "photos/p/i/a", "photos/p/i/b.jpg").map(::referenced))

        assertEquals(1L, db.photoQueries.softDelete(NOW + 1, a).value)
        assertTrue(referenced("photos/p/i/a.jpg"), "photo b with another hash still names the path")
        assertEquals(1L, db.photoQueries.softDelete(NOW + 2, b).value)
        assertFalse(referenced("photos/p/i/a.jpg"), "a soft-deleted row names no path")
    }

    @Test fun `a photo of a discarded draft, a deleted room or a finalized inspection still names its path`() {
        val discarded = photo("photos/p/1.jpg").first
        val room = photo("photos/p/2.jpg").second
        val finalized = photo("photos/p/3.jpg").first
        assertEquals(1L, db.inspectionQueries.discardDraft(NOW + 1, discarded).value)
        assertEquals(1L, driver.execute(null, "UPDATE room_instance SET deleted_at = ${NOW + 1} WHERE id = '$room'", 0).value)
        assertEquals(1L, db.inspectionQueries.finalizeIfDraft(finalized_at = NOW + 1, data_hash = "h", updated_at = NOW + 1, id = finalized).value)

        assertEquals(listOf(true, true, true), (1..3).map { referenced("photos/p/$it.jpg") })
    }

    @Test fun `each path of an active photo or audio row is listed once, in path order, whatever its room or inspection`() {
        val (draft, room) = photo("photos/p/c.jpg")
        assertEquals(1L, db.inspectionQueries.discardDraft(NOW + 1, draft).value)
        assertEquals(1L, driver.execute(null, "UPDATE room_instance SET deleted_at = ${NOW + 1} WHERE id = '$room'", 0).value)
        repeat(2) { photo("photos/p/b.jpg", "h-$it") }
        val (inspection, itemRoom, removed) = photo("photos/p/removed.jpg")
        assertEquals(1L, db.photoQueries.softDelete(NOW + 1, removed).value)
        val item = DbTestFixtures.insertInspectionItem(db, uuid, inspection, itemRoom)
        listOf("audio/p/a.m4a", "audio/p/removed.m4a").forEach { assertEquals(1L, db.audioQueries.insert(uuid.next(), item, it, "h", NOW, NOW).value) }
        assertEquals(1L, driver.execute(null, "UPDATE audio SET deleted_at = ${NOW + 1} WHERE rel_path = 'audio/p/removed.m4a'", 0).value)

        assertEquals(listOf("audio/p/a.m4a", "photos/p/b.jpg", "photos/p/c.jpg"), db.photoQueries.selectActiveAssetPaths().executeAsList())
    }

    private companion object {
        const val NOW = DbTestFixtures.NOW
    }
}
