package nz.myinspection.app.platform.composition

import java.io.File
import java.lang.reflect.Proxy
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import nz.myinspection.app.platform.AppStorageEnvironment
import nz.myinspection.core.application.*

class RestoreSwapTaskTest {
    private val root = createTempDirectory("restore-task-").toRealPath().toFile()
    private val data = File(root, "ce"); private val noBackup = File(data, "no_backup"); private val staging = File(noBackup, "staging")
    private val database = File(data, "databases/myinspection.db"); private val media = File(data, "files/media"); private val synced = mutableSetOf<File>()
    private val environment = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AppStorageEnvironment::class.java)) { _, method, args ->
        when (method.name) {
            "isDeviceProtectedStorage" -> false
            "getAppDataDir" -> data
            "getDeviceProtectedDataDir" -> File(root, "de")
            "getNoBackupFilesDir" -> noBackup
            "usableBytes" -> if ((args[0] as File).isDirectory) 1L shl 30 else 0L // as Android does
            else -> error(method.name)
        }
    } as AppStorageEnvironment
    private fun swap() = restoreSwap(environment, database, media, { synced += it }) { fail("no database opens") }
    private fun write(file: File, text: String) { file.parentFile.mkdirs(); file.writeText(text) }

    @BeforeTest fun setUp() { synced.clear(); for (file in listOf(noBackup, media, database.parentFile, File(root, "de"))) file.mkdirs() }
    @AfterTest fun tearDown() { root.deleteRecursively() }

    @Test fun `a start ends an unfinished restore in the folders of the app and keeps the markers of the report import`() {
        write(database, "new"); write(File(noBackup, "restore-journal/run/old/myinspection.db"), "old"); File(noBackup, "restore-journal/run/media").mkdirs()
        for (name in listOf("restore/x", "backup/x", "report-import/m.import")) write(File(staging, name), name)
        assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run())
        assertEquals(listOf("old", "NOT_RESTORED"), listOf(database.readText(), File(noBackup, "restore-journal").list()!!.single()))
        assertEquals(listOf("report-import/m.import"), staging.walk().filter { it.isFile }.map { it.readText() }.toList())
        assertTrue(synced.containsAll(listOf(noBackup, database.parentFile, media.parentFile)), "$synced")
    }

    @Test fun `a backup works on the database and the photos of the app, in a folder that the next start empties`() {
        val files = backupFiles(environment, database, media) { fail("no database opens") }
        assertEquals(listOf(database, media, File(staging, "backup")), listOf(files.database, files.mediaRoot, files.staging))
        write(File(files.staging, "snapshot.db"), "left by a backup"); assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run()); assertFalse(files.staging.exists())
    }

    @Test fun `a request reads the free space of a folder that exists`() {
        write(File(staging, "restore/myinspection.db"), "new"); media.delete() // Only a photo makes the media folder.
        assertEquals(RestoreRequest.STANDS, StagingFolder.claim(File(staging, "restore"))!!.use { swap().request(it) })
        assertTrue(File(noBackup, "restore-journal/ready/myinspection.db").isFile); assertContains(synced, staging)
    }

    @Test fun `the first start after an update finds nothing and makes nothing`() {
        media.delete(); val before = root.walk().toList()
        assertEquals(RecoveryStatus.COMPLETED, RestoreSwapTask(::swap).run()); assertEquals(before, root.walk().toList())
    }

    @Test fun `a storage that the policy refuses keeps the database closed`() {
        noBackup.delete(); noBackup.writeText("no folder")
        assertEquals(RecoveryStatus.PENDING, RestoreSwapTask(::swap).run())
    }
}
