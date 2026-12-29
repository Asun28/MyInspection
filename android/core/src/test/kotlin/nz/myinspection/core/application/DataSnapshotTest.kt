package nz.myinspection.core.application

import app.cash.sqldelight.db.*
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.sql.*
import java.util.Properties
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.core.db.*
import nz.myinspection.core.media.*

/** An assembly on a SQLite file with real photo files, in a folder of its own. */
internal class DataFixture {
    val root: File = createTempDirectory("app-data-").toFile()
    private val live = File(root, "live.db")
    /** SQLite does not wait for the disk here, because no test needs this file after a power cut. The driver opens a new connection for each statement outside a transaction, so the setting is a property of the driver and no PRAGMA. */
    val driver = JdbcSqliteDriver("jdbc:sqlite:${live.path}", Properties().apply { setProperty("synchronous", "OFF") }, MyInspectionDatabase.Schema)
    private val uuid = Uuid7Generator()
    val assembly = assertIs<AssemblyResult.Ready>(ApplicationAssembly.assemble(emptyList(), { MyInspectionDatabase(driver) }, ClockMs { NOW }, uuid)).assembly
    val db = assembly.database
    val writes = mutableListOf<Int?>()
    /** Each time a reader looks for the database file, another connection tries to write a property. [writes] gets the SQLite error, or null. */
    val files = AppDataFiles(object : File(live.path) {
        override fun exists() = super.exists().also { writes += (runCatching { writeBeside() }.exceptionOrNull() as SQLException?)?.errorCode }
    }, File(root, "media"), File(root, "staging"), ::openAsTheApp)
    private fun writeBeside() = DriverManager.getConnection("jdbc:sqlite:${live.path}?busy_timeout=0")
        .use { it.createStatement().execute("INSERT INTO property VALUES ('beside', 'x', 'RENTAL', 0, 1, 1, NULL)") }

    /** An imported photo in a new draft; null [bytes] leaves its file out. */
    fun photo(version: Long, bytes: String?): String {
        val property = DbTestFixtures.insertProperty(db, uuid)
        val draft = DbTestFixtures.insertDraftInspection(db, uuid, property, DbTestFixtures.insertTemplateVersion(db, uuid, version = version))
        val path = MediaPaths.photoRelPath(property, draft, uuid.next())
        db.photoQueries.insert(uuid.next(), null, DbTestFixtures.insertRoomInstance(db, uuid, draft), path, "source hash", null, "IMPORTED", 0, NOW, NOW)
        if (bytes != null) File(files.mediaRoot, path).apply { parentFile.mkdirs() }.writeText(bytes)
        return path
    }
    fun execute(sql: String) = driver.execute(null, sql, 0)
    fun close() { driver.close(); root.deleteRecursively() }
    companion object { const val NOW = DbTestFixtures.NOW }
}

class DataSnapshotTest {
    private lateinit var data: DataFixture
    @BeforeTest fun setUp() { data = DataFixture() }
    @AfterTest fun tearDown() = data.close()

    @Test fun `a snapshot holds the database of one moment and the stored bytes of each photo`() {
        val path = data.photo(1, "stored jpeg")
        val sources = assertIs<DataSnapshot.Ready>(data.assembly.takeSnapshot(data.files)).sources
        assertEquals(listOf<Int?>(5), data.writes, "SQLITE_BUSY: no write runs beside the copy")
        assertEquals(listOf("db.sqlite" to null, path to path.split('/')[1]), sources.map { it.entry.relPath to it.ownerPropertyId })
        assertEquals("stored jpeg", sources[1].openStream().use { it.reader().readText() })
        for (source in sources) assertEquals(source.openStream().use { it.readBytes() }.let { ContentHash.sha256Hex(it) to it.size.toLong() }, source.entry.run { sha256 to sizeBytes })
        val copy = File(data.root, "copy.db").apply { sources[0].openStream().use { writeBytes(it.readBytes()) } }
        JdbcSqliteDriver("jdbc:sqlite:${copy.path}").use { assertEquals(listOf(path), MyInspectionDatabase(it).photoQueries.selectActiveAssetPaths().executeAsList()) }
    }

    @Test fun `each missing file is named, and a snapshot fails in write-ahead mode, on a failed copy or a transaction around it`() {
        val gone = listOf(data.photo(1, null), data.photo(2, null).also { File(data.files.mediaRoot, it).mkdirs() })
        data.photo(3, "stored jpeg")
        assertEquals(DataSnapshot.MissingFiles(gone.sorted()), data.assembly.takeSnapshot(data.files))
        data.execute("PRAGMA journal_mode = WAL")
        assertEquals(DataSnapshot.Failed, data.assembly.takeSnapshot(data.files))
        data.execute("PRAGMA journal_mode = TRUNCATE")
        assertFailsWith<IllegalStateException> { data.db.transaction { data.assembly.takeSnapshot(data.files) } }
        data.execute("UPDATE photo SET rel_path = '../live.db'")
        assertEquals(DataSnapshot.MissingFiles(listOf("../live.db")), data.assembly.takeSnapshot(data.files), "a file outside the media folder")
        val blocked = File(data.root, "blocked").apply { writeText("a file in the place of the folder") }
        assertEquals(DataSnapshot.Failed, data.assembly.takeSnapshot(data.files, blocked))
    }

    @Test fun `the fixture does not wait for the disk, and a file that is opened as the app does`() {
        fun level(driver: SqlDriver) = driver.executeQuery(null, "PRAGMA synchronous", { QueryResult.Value(it.next().value to it.getLong(0)) }, 0).value
        assertEquals(true to 0L, level(data.driver), "OFF")
        assertEquals(true to 2L, openAsTheApp(File(data.root, "other.db")).use(::level), "FULL")
    }
}
