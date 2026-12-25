package nz.myinspection.core.template

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import nz.myinspection.core.db.ClockMs
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Uuid7Generator
import nz.myinspection.core.db.assertUuidV7Ids
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

/**
 * 入库/读回的往返测试，跑在 JdbcSqliteDriver 内存库上（真 SQLite，非 mock——`check_item_def` 的
 * 守卫与唯一索引都是真的在起作用）。
 * Mutation receipt (2026-09-07): TemplateStore.kt SHA-256
 * ae8412b5d4f8c510d616648937d4c5ee89b989570591811f32f45aaa76b18783.
 * Command from worktree root: cmd /c android\gradlew.bat -p android --offline --no-daemon -q
 * --rerun-tasks --no-build-cache :core:test --tests "nz.myinspection.core.template.TemplateStoreTest"
 * Removing the type predicate, removing the version predicate, and changing 2L to 1L each exited 1
 * in `current Routine never falls back to v1 other types or a newer version`.
 * Replacing templateRoomDefQueries.insert(...).value with 1L (no write, claimed success) exited 1
 * in `persist then read round-trips the whole template`, revalidating the existing A6 room-write guard.
 * Every required failure was a fresh AssertionError, not a compile failure. Exact source bytes restored;
 * the same command exited 0 with all 17 tests passing before this receipt comment was appended.
 */
class TemplateStoreTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: MyInspectionDatabase
    private lateinit var store: TemplateStore

    private val now = 1_700_000_000_000L

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MyInspectionDatabase.Schema.create(driver)
        database = MyInspectionDatabase(driver)
        store = TemplateStore(database, Uuid7Generator(), ClockMs { now })
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun loadRoutine(): LoadedTemplate =
        TemplateLoader.load(TemplateTestFixtures.routineTemplate().byteInputStream())

    private fun loadRoutineWithRooms(): LoadedTemplate =
        TemplateLoader.load(TemplateTestFixtures.routineTemplateWithRooms().byteInputStream())

    @Test
    fun `current Routine never falls back to v1 other types or a newer version`() {
        assertNull(store.currentRoutineVersionId())
        persistVersion(1)
        assertNull(store.currentRoutineVersionId())
        persistVersion(2, "INGOING")
        assertNull(store.currentRoutineVersionId())
        persistVersion(3)
        assertNull(store.currentRoutineVersionId())
    }

    @Test
    fun `current Routine selects the stored v2 identity independently of insertion order`() {
        persistVersion(2, "INGOING")
        persistVersion(3)
        persistVersion(1)
        val v2 = persistVersion(2)
        assertEquals(v2, store.currentRoutineVersionId())
        assertEquals(2, store.read(v2)?.version)
    }

    @Test
    fun `deleted v2 is unavailable while old identities remain readable`() {
        val historicalV1 = persistVersion(1)
        val deletedV2 = persistVersion(2)
        driver.execute(null, "UPDATE template_version SET deleted_at = 1700000000001 WHERE id = '$deletedV2'", 0)
        assertNull(store.currentRoutineVersionId())
        assertEquals(1, store.read(historicalV1)?.version)
        assertEquals(2, store.read(deletedV2)?.version)
        val activeV2 = persistVersion(2)
        assertNotEquals(deletedV2, activeV2)
        assertEquals(activeV2, store.currentRoutineVersionId())
        assertEquals(2, store.read(deletedV2)?.version)
    }

    private fun persistVersion(version: Int, type: String = "ROUTINE"): String =
        store.persist(TemplateLoader.load(TemplateTestFixtures.template(type = type, version = version).byteInputStream()))

    @Test
    fun `persist then read round-trips the whole template`() {
        val loaded = loadRoutineWithRooms()

        val versionId = store.persist(loaded)

        assertEquals(loaded.template, store.read(versionId))
    }

    @Test
    fun `an item without Chinese text is accepted, stored and read back without it`() {
        val blank = TemplateTestFixtures.item(textZh = "")
        val missing = TemplateTestFixtures.item(stableId = "KIT-BENCH-02", textZh = "").replace("\"textZh\":\"\",", "")
        val json = TemplateTestFixtures.template(items = listOf(blank, missing))
        assertEquals(emptyList(), TemplateLoader.validate(Json.decodeFromString<Template>(json)))
        val loaded = TemplateLoader.load(json.byteInputStream())
        assertEquals(listOf("", ""), loaded.template.items.map { it.textZh })
        assertEquals(loaded.template, store.read(store.persist(loaded)))
    }

    @Test
    fun `repeatable rooms persist with their exact values and array sort`() {
        val versionId = store.persist(loadRoutineWithRooms())

        val rows = roomRows(versionId)
        assertEquals(listOf("BEDROOM", "KITCHEN"), rows.map { it.key })
        assertEquals(listOf(1L, 0L), rows.map { it.repeatable })
        assertEquals(listOf(0L, 1L), rows.map { it.sort })
        val read = store.read(versionId) ?: error("persisted template must be readable")
        assertEquals(true, read.rooms.single { it.key == "BEDROOM" }.repeatable)
        assertEquals(false, read.rooms.single { it.key == "KITCHEN" }.repeatable)
        assertNotEquals(read.rooms[0], read.rooms[1])
    }

    @Test
    fun `read keeps historical items and rooms after their definitions are soft deleted`() {
        val versionId = store.persist(loadRoutineWithRooms())
        driver.execute(null, "UPDATE check_item_def SET deleted_at = 1700000000001 WHERE stable_id = 'KIT-BENCH-01'", 0)
        driver.execute(null, "UPDATE template_room_def SET deleted_at = 1700000000001 WHERE room_key = 'BEDROOM'", 0)

        assertEquals(2, database.checkItemDefQueries.selectByTemplateVersion(versionId).executeAsList().size)
        val historical = store.read(versionId) ?: error("persisted template must be readable")
        assertEquals(3, historical.items.size)
        assertEquals(2, historical.rooms.size)
    }

    @Test
    fun `room read order stays deterministic when sort values collide`() {
        val versionId = store.persist(loadRoutineWithRooms())
        driver.execute(
            null,
            """UPDATE template_room_def
                SET sort = 0,
                    id = CASE room_key WHEN 'BEDROOM' THEN 'z-room' ELSE 'a-room' END
                WHERE template_version_id = '$versionId'""".trimIndent(),
            0,
        )

        val first = store.read(versionId)?.rooms ?: error("persisted template must be readable")
        val second = store.read(versionId)?.rooms ?: error("persisted template must be readable")
        assertEquals(listOf("KITCHEN", "BEDROOM"), first.map { it.key })
        assertEquals(first, second)
    }

    private data class RoomRow(val key: String, val repeatable: Long, val sort: Long)

    private fun roomRows(versionId: String): List<RoomRow> =
        driver.executeQuery(
            null,
            "SELECT room_key, repeatable, sort FROM template_room_def WHERE template_version_id = '$versionId' ORDER BY sort, id",
            { cursor ->
                val rows = mutableListOf<RoomRow>()
                while (cursor.next().value) {
                    rows += RoomRow(cursor.getString(0)!!, cursor.getLong(1)!!, cursor.getLong(2)!!)
                }
                QueryResult.Value(rows)
            },
            0,
        ).value

    @Test
    fun `read items reject element replacement through a mutable list cast`() {
        val versionId = store.persist(loadRoutineWithRooms())
        val read = store.read(versionId) ?: error("persisted template must be readable")
        val beforeReplacement = read.items.toList()
        val mutableItems = read.items as MutableList<TemplateItem>

        assertFailsWith<UnsupportedOperationException> {
            mutableItems[0] = mutableItems[1]
        }

        assertEquals(beforeReplacement, read.items)
        assertFailsWith<UnsupportedOperationException> {
            (read.rooms as MutableList).clear()
        }
    }

    @Test
    fun `persist records the type, version and timestamp on template_version`() {
        // content_hash 那一列另有专测（见「the stored content hash is the SHA-256 of the source bytes」），
        // 这里不重复断言，免得两处测同一件事、剪枝时分不清哪条才是它的真正守卫。
        val versionId = store.persist(loadRoutine())

        val row = database.templateVersionQueries.selectById(versionId).executeAsOne()
        assertEquals("ROUTINE", row.type)
        assertEquals(1L, row.version)
        assertEquals(now, row.created_at)
    }

    @Test
    fun `persist writes a UUIDv7 id on each template_version, template_room_def and check_item_def row`() {
        store.persist(loadRoutineWithRooms())

        assertUuidV7Ids(driver, "template_version", "template_room_def", "check_item_def")
    }

    @Test
    fun `persisted sort follows the template array order`() {
        // 往返相等测不到这条：`selectByTemplateVersion` 的次级排序键是 id，而 UUIDv7 单调，
        // 于是"全部 sort 都写 0"照样按插入序读回来。sort 要单独逐值断言。
        val versionId = store.persist(loadRoutine())

        val defs = database.checkItemDefQueries.selectByTemplateVersion(versionId).executeAsList()
        assertEquals(listOf("KIT-BENCH-01", "KIT-ROOM-01", "BED-WALL-01"), defs.map { it.stable_id })
        assertEquals(listOf(0L, 1L, 2L), defs.map { it.sort })
    }

    @Test
    fun `allowed statuses land as a JSON array on check_item_def`() {
        val versionId = store.persist(loadRoutine())

        val first = database.checkItemDefQueries.selectByTemplateVersion(versionId).executeAsList().first()
        assertEquals("""["GOOD","FAIR","POOR","NOT_APPLICABLE"]""", first.allowed_statuses)
        assertEquals("ADVERSE_ONLY", first.photo_rule)
    }

    @Test
    fun `read returns null for an unknown template version`() {
        assertNull(store.read("no-such-version"))
    }

    @Test
    fun `the same type and version cannot be persisted twice`() {
        val loaded = loadRoutine()
        store.persist(loaded)

        // 唯一索引的存在本身另有测试（DbUniqueConstraintsTest）；这里测的是 store **不吞**它——
        // 「同版本号不同内容」正是要被人看见的时刻。
        val ex = assertFailsWith<Exception> { store.persist(loaded) }
        assertTrue(
            ex.message.orEmpty().contains("UNIQUE", ignoreCase = true),
            "expected a UNIQUE constraint violation, got: ${ex.message}",
        )
        assertEquals(1, database.templateVersionQueries.selectActive().executeAsList().size)
    }

    @Test
    fun `a failure part-way through leaves no half template behind`() {
        // 在**第二条**项定义上注入驱动级失败（磁盘/连接在写到一半时出错——校验拦不住的那类），
        // 检验"版本行 + 已写入的前几条项定义"是否整体回滚。半份模板比整体失败坏得多：
        // 报告会静默少项，而那一版的 (type, version) 已被唯一索引占住，正确的重灌再也进不来。
        val storeOnFailingDriver = storeOn(ItemInsertFault.Mode.THROW)

        assertFailsWith<IllegalStateException> { storeOnFailingDriver.persist(loadRoutine()) }

        assertEquals(emptyList(), database.templateVersionQueries.selectActive().executeAsList())
    }

    @Test
    fun `an item definition that writes zero rows aborts the whole persist`() {
        // `check_item_def.insert` 是带 WHERE EXISTS 守卫的 INSERT…SELECT：前提不满足时**0 行、不报错**（L215）。
        // 让驱动如实返回 0 行（而不是抛异常）——这是那条守卫真实的失败形态，也是 persist 里
        // `affected == 1L` 检查唯一能被触发的路径。少了这道检查，模板会静默少一条项目。
        val storeOnFailingDriver = storeOn(ItemInsertFault.Mode.RETURN_ZERO_ROWS)

        val ex = assertFailsWith<IllegalStateException> { storeOnFailingDriver.persist(loadRoutine()) }

        assertTrue(
            ex.message.orEmpty().contains("affected 0 rows"),
            "expected the affected-rows guard to fire, got: ${ex.message}",
        )
        assertEquals(emptyList(), database.templateVersionQueries.selectActive().executeAsList())
    }

    @Test
    fun `a room definition that writes zero rows aborts the whole persist`() {
        val guardedStore = TemplateStore(
            MyInspectionDatabase(RoomInsertZeroRows(driver)),
            Uuid7Generator(),
            ClockMs { now },
        )

        val ex = assertFailsWith<IllegalStateException> { guardedStore.persist(loadRoutineWithRooms()) }

        assertTrue(
            ex.message.orEmpty().contains("template_room_def insert affected 0 rows"),
            "expected the room affected-rows guard to fire, got: ${ex.message}",
        )
        assertEquals(emptyList(), database.templateVersionQueries.selectActive().executeAsList())
    }

    private fun storeOn(mode: ItemInsertFault.Mode): TemplateStore =
        TemplateStore(MyInspectionDatabase(ItemInsertFault(driver, mode)), Uuid7Generator(), ClockMs { now })

    @Test
    fun `the stored content hash is the SHA-256 of the source bytes`() {
        // 端到端钉住那条不变量：字节 → load → persist → 库里那一列。
        // LoadedTemplate 的构造器是 private、唯一出生点只收字节，所以"拿一份合法模板配个随手写的哈希入库"
        // 这条路根本不存在——它不是被运行期拦下的，而是写不出来（编译不过）。
        val versionId = store.persist(TemplateLoader.load(TemplateTestFixtures.GOLDEN_JSON.byteInputStream()))

        assertEquals(
            TemplateTestFixtures.GOLDEN_SHA256,
            database.templateVersionQueries.selectById(versionId).executeAsOne().content_hash,
        )
    }
}

/**
 * 在第 2 条 `check_item_def` INSERT 上注入故障的驱动包装：把"写到一半出问题"变成可测事件。
 * 两种形态对应两类真实失败——[Mode.THROW] = 驱动/磁盘报错；[Mode.RETURN_ZERO_ROWS] = SQL 执行成功
 * 但 WHERE EXISTS 守卫未命中、**0 行受影响且不报错**（L215 那类静默失败）。
 * 其余成员一律委托（`by delegate`），故除注入点外行为与真驱动完全一致。
 */
private class ItemInsertFault(
    private val delegate: SqlDriver,
    private val mode: Mode,
) : SqlDriver by delegate {
    enum class Mode { THROW, RETURN_ZERO_ROWS }

    private var itemInserts = 0

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        if (sql.contains("INSERT INTO check_item_def") && ++itemInserts == 2) {
            when (mode) {
                Mode.THROW -> throw IllegalStateException("injected driver failure on the 2nd item definition")
                Mode.RETURN_ZERO_ROWS -> return QueryResult.Value(0L)
            }
        }
        return delegate.execute(identifier, sql, parameters, binders)
    }
}

/** Makes the first guarded room-definition insert report success with zero affected rows. */
private class RoomInsertZeroRows(private val delegate: SqlDriver) : SqlDriver by delegate {
    private var intercepted = false

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        if (!intercepted && sql.contains("INSERT INTO template_room_def")) {
            intercepted = true
            return QueryResult.Value(0L)
        }
        return delegate.execute(identifier, sql, parameters, binders)
    }
}
