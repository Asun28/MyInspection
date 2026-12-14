package nz.myinspection.core.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Literal SQLite vectors for the v6 -> v7 schema of plans/capture-2.md wave 3. */
class SchemaV7Test {
    private var driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private var temporary: Path? = null

    @AfterTest fun tearDown() {
        driver.close()
        temporary?.let(Files::delete)
    }

    @Test fun `migration 6 keeps every photo row with no item stable id and adds no policy row`() {
        val file = Files.createTempFile("schema-v6-", ".db").also { temporary = it }
        Files.copy(Path.of("src/main/sqldelight/databases/6.db"), file, StandardCopyOption.REPLACE_EXISTING)
        driver.close()
        driver = JdbcSqliteDriver("jdbc:sqlite:$file")
        sql("INSERT INTO inspection VALUES ('old','ROUTINE','p',NULL,'t',10,NULL,NULL,'DRAFT',NULL,NULL,1,2,NULL)")
        sql("INSERT INTO photo VALUES ('ph','item','room','photos/ph.jpg','c',5,'CAMERA',1,3,4,NULL)")
        val photo = rows("SELECT id,inspection_item_id,room_instance_id,rel_path,content_hash,exif_time_ms,source,privacy_flag,created_at,updated_at,deleted_at FROM photo", 11)
        MyInspectionDatabase.Schema.migrate(driver, 6, 7)
        assertEquals(photo, rows("SELECT id,inspection_item_id,room_instance_id,rel_path,content_hash,exif_time_ms,source,privacy_flag,created_at,updated_at,deleted_at FROM photo", 11))
        assertEquals(listOf(listOf<String?>(null)), rows("SELECT item_stable_id FROM photo", 1))
        assertEquals(emptyList(), rows("SELECT inspection_id FROM inspection_photo_policy", 1))
        assertPolicyContract(MyInspectionDatabase(driver))
    }

    @Test fun `fresh v7 stores an item stable id and the policy contract`() {
        assertEquals(7L, MyInspectionDatabase.Schema.version)
        MyInspectionDatabase.Schema.create(driver)
        sql("INSERT INTO inspection VALUES ('old','ROUTINE','p',NULL,'t',10,NULL,NULL,'DRAFT',NULL,NULL,1,2,NULL)")
        sql("INSERT INTO photo (id,room_instance_id,item_stable_id,rel_path,content_hash,source,privacy_flag,created_at,updated_at) VALUES ('ph','room','KIT-OVEN-01','photos/ph.jpg','c','CAMERA',0,1,1)")
        assertEquals(listOf(listOf<String?>("KIT-OVEN-01", null)), rows("SELECT item_stable_id,inspection_item_id FROM photo", 2))
        assertPolicyContract(MyInspectionDatabase(driver))
    }

    /** Needs a DRAFT inspection 'old' with no policy row. */
    private fun assertPolicyContract(db: MyInspectionDatabase) {
        val q = db.inspectionPhotoPolicyQueries
        assertEquals(null, q.selectByInspection("old").executeAsOneOrNull())
        sql("INSERT INTO inspection VALUES ('done','ROUTINE','p',NULL,'t',10,NULL,NULL,'FINALIZED',20,'h',1,2,NULL)")
        assertEquals(0L, q.insert("done", "EVERY_RATED_ITEM", 5).value)
        assertEquals(0L, q.insert("absent", "EVERY_RATED_ITEM", 5).value)
        assertEquals(1L, q.insert("old", "EVERY_RATED_ITEM", 5).value)
        assertEquals("EVERY_RATED_ITEM", q.selectByInspection("old").executeAsOne())
        assertFailsWith<Exception> { q.insert("old", "ADVERSE_ONLY", 6) }
        assertEquals("EVERY_RATED_ITEM", q.selectByInspection("old").executeAsOne())
        sql("INSERT INTO inspection VALUES ('new','ROUTINE','p',NULL,'t',10,NULL,NULL,'DRAFT',NULL,NULL,1,2,NULL)")
        assertFailsWith<Exception> { q.insert("new", "EVERY_ITEM", 5) }
        assertEquals(1L, q.insert("new", "ADVERSE_ONLY", 5).value)
        assertEquals(listOf(listOf<String?>("new", "ADVERSE_ONLY", "5"), listOf("old", "EVERY_RATED_ITEM", "5")),
            rows("SELECT inspection_id,photo_policy,created_at FROM inspection_photo_policy ORDER BY inspection_id", 3))
    }

    private fun sql(statement: String) { driver.execute(null, statement, 0) }

    private fun rows(statement: String, columns: Int): List<List<String?>> = driver.executeQuery(null, statement, { cursor ->
        val result = mutableListOf<List<String?>>()
        while (cursor.next().value) result += (0 until columns).map { cursor.getString(it) }
        QueryResult.Value(result)
    }, 0).value
}
