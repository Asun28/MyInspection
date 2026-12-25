package nz.myinspection.core.application

import app.cash.sqldelight.db.SqlDriver
import java.io.*
import kotlin.test.*
import nz.myinspection.core.db.MyInspectionDatabase

/** The swap with SQLite files. Windows refuses to rename an open file, so there each rename also shows that the check closed the database. */
class RestoreCheckTest {
    private lateinit var phone: SwapFixture
    private lateinit var old: DataFixture
    private lateinit var backup: DataFixture
    private lateinit var photo: String
    private val synced = mutableSetOf<File>(); private var free = Long.MAX_VALUE
    @BeforeTest fun setUp() {
        phone = SwapFixture(); old = DataFixture(); backup = DataFixture()
        old.photo(1, "old jpeg"); photo = backup.photo(1, "new jpeg"); backup.photo(2, "new jpeg 2")
        File(old.files.database.path).copyTo(phone.database); old.files.mediaRoot.copyRecursively(phone.media)
        for (side in SIDE_FILES) File(phone.database.path + side).writeText("of the old database")
    }
    @AfterTest fun tearDown() { old.close(); backup.close(); phone.close() }

    /** The backup of an older app, unpacked into the staging folder. */
    private fun unpack(): File = phone.staging.also { folder ->
        val copy = File(backup.files.database.path).copyTo(File(folder, "myinspection.db")); backup.files.mediaRoot.copyRecursively(File(folder, "media"))
        openAsTheApp(copy).use { for (sql in listOf("DROP TABLE notice_delivery_correction", "PRAGMA user_version = 7")) it.execute(null, sql, 0) }
        File("${copy.path}-journal").delete()
    }
    private fun swap(media: File = phone.media, open: (File) -> SqlDriver = ::openAsTheApp) = RestoreSwap(phone.database, media, phone.journal, listOf(phone.staging), { free }, { synced += it }, open)
    private fun ask(answer: RestoreRequest = RestoreRequest.STANDS) = assertEquals(answer, StagingFolder.claim(phone.staging)!!.use { swap().request(it) })
    private fun version(file: File) = RandomAccessFile(file, "r").use { it.seek(60); it.readInt() }.toLong()
    private fun RestoreSwap.ends() = phone.start(::run) to end
    private fun live() = phone.root.walk().filter { it.isFile && "no_backup" !in it.path }.associate { it.relativeTo(phone.root).path to it.readBytes().toList() }

    @Test fun `the database and the photos of a backup replace the old ones, and an older schema is migrated`() {
        assertEquals(7, version(File(unpack(), "myinspection.db"))); free = 0; ask(RestoreRequest.LOW_STORAGE); free = Long.MAX_VALUE; ask()
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.RESTORED, swap().ends()); assertEquals(MyInspectionDatabase.Schema.version, version(phone.database), "the swap migrated it")
        assertTrue(synced.containsAll(listOf(phone.database.parentFile, phone.media.parentFile, phone.journal)), "$synced")
        assertEquals(DatabaseCheck.Complete(2, 0, 2, 2), checkRestored(phone.database, phone.media, ::openAsTheApp))
        openAsTheApp(phone.database).use { assertContains(MyInspectionDatabase(it).photoQueries.selectActiveAssetPaths().executeAsList(), photo) }
        assertEquals(listOf("new jpeg", "new jpeg 2"), phone.media.walk().filter { it.isFile }.map { it.readText() }.sorted().toList())
    }

    @Test fun `data that does not pass the check in the live place gives every old byte back`() {
        val before = live()
        val changes = listOf<Pair<String, (File) -> Unit>>("a photo is gone" to { File(it, "media/$photo").delete() }, "one file more" to { File(it, "media/x.jpg").writeText("x") },
            "a damaged page" to { File(it, "myinspection.db").run { writeBytes(readBytes().also { all -> all.fill(1, 4096, 8192) }) } }, "no database" to { File(it, "myinspection.db").writeText("") },
            "a newer app" to { RandomAccessFile(File(it, "myinspection.db"), "rw").use { file -> file.seek(60); file.writeInt(99) } })
        for ((case, change) in changes) {
            change(unpack()); ask()
            assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap().ends(), case); assertEquals(before, live(), case)
        }
        val unreadable = object : File(phone.media.path) { override fun listFiles(): Array<File>? = null }; unpack(); ask()
        val inner = object : File(phone.media, "photos") { override fun listFiles(): Array<File>? = null }; val nested = object : File(phone.media.path) { override fun listFiles() = arrayOf<File>(inner) }
        assertTrue(inner.isDirectory)
        for (folder in listOf(unreadable, nested, File(phone.root, "none"))) assertEquals(DatabaseCheck.NotChecked, checkRestored(phone.database, folder, ::openAsTheApp))
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap(unreadable).ends()); assertEquals(before, live(), "photos that cannot be listed")
    }

    @Test fun `a process that ends in the check leaves the old data, and nothing beside the live database`() {
        val before = live(); val folders = mutableListOf<File>(); unpack(); ask()
        val dies = swap { file -> folders += file.parentFile; openAsTheApp(file).also { if (file == phone.database) { it.close(); throw ProcessEnd() } } }
        assertNull(phone.start(dies::run)); assertEquals(listOf(phone.run, phone.database.parentFile), folders, "the temporary database lies in the folder of the swap")
        File(phone.run, "schema1.db").writeText("what a killed check leaves"); phone.write(File(phone.staging, "x"), "a leftover")
        assertEquals(RecoveryStatus.COMPLETED to RestoreEnd.NOT_RESTORED, swap { fail("it checks once") }.ends()); assertEquals(before, live()); assertEquals(emptyMap(), phone.texts(phone.journal.parentFile))
    }
}
