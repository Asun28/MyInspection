package nz.myinspection.app.media

import java.io.*
import java.util.concurrent.CancellationException
import kotlin.concurrent.thread
import kotlin.test.*
import nz.myinspection.core.media.PhotoTarget

class PhotoLeftoversTest {
    private val folder = "photos/${MediaTestDirs.OWN_PROPERTY}/inspection-1"
    private fun storage(dirs: MediaTestDirs) = PhotoRuntimeStorage(dirs.root, "db")
    private fun names(root: File) = root.walk().filter { it.isFile }.map { it.name }.sorted().toList()

    @Test fun `the unfinished files of photos go, and each other file stays`() = MediaTestDirs.use { dirs ->
        val kept = listOf("$folder/a.jpg", "$folder/a.jpg.pending", "$folder/b.jpg-1x.tmp", "$folder/c.jpg-1xtmp", "$folder/d.jpg-1.tmp.pending", "$folder/e.jpg-.tmp", "photos/x/f.jpg-1.tmp", "$folder/deep/g.jpg-1.tmp", "audio/x/y/h.jpg-1.tmp", "$folder/i.jpg-1.tmp/in-a-folder")
        (kept + "$folder/a.jpg-12.tmp" + "$folder/new.jpg-9223372036854775807.tmp" + "photos/${MediaTestDirs.OWN_PROPERTY}/entry/j.jpg-1.tmp" + "photos/entry/entry/k.jpg-1.tmp").forEach { dirs.write(it, "photo") }
        assertTrue(storage(dirs).clearLeftovers()); assertEquals(kept.map { it.substringAfterLast('/') }.sorted(), names(dirs.root))
        assertTrue(storage(dirs).clearLeftovers(), "a second run finds nothing"); assertTrue(PhotoRuntimeStorage(File(dirs.root, "new"), "db").clearLeftovers(), "a new app has no media folder")
    }

    @Test fun `no linked folder is entered, and a file that cannot be deleted does not stop the others`() = MediaTestDirs.use { dirs ->
        val outside = File(dirs.container, "outside/inspection-1").also { it.mkdirs() }.resolve("a.jpg-1.tmp").also { it.writeText("not ours") }; File(dirs.root, "photos").mkdirs(); dirs.alias(File(dirs.root, "photos/linked"), File(dirs.container, "outside"))
        val listed = mutableListOf<String>(); assertTrue(storage(dirs).clearLeftovers(list = { listed += it.name; it.list() })); assertEquals(listOf("media", "photos") to true, listed to outside.isFile)
        listOf("a", "b", "c").forEach { dirs.write("$folder/$it.jpg-1.tmp", "photo") }
        listOf<() -> Boolean>({ throw IOException("in use") }, { throw SecurityException() }, { false }).forEach { first ->
            var asked = 0; assertFalse(storage(dirs).clearLeftovers { _, _ -> asked++ > 0 || first() }); assertEquals(3, asked)
        }
    }

    @Test fun `a folder that cannot be read does not stop the others, in each order, and an error goes through`() = MediaTestDirs.use { dirs ->
        fun listing(isLast: Boolean, bad: () -> Array<String>?) = { file: File -> if (file.name.startsWith("bad")) bad() else file.list()?.sortedBy { it.startsWith("bad") == isLast }?.toTypedArray() }
        for (hidden in listOf("photos/bad/inspection-1", "photos/own/bad")) for (isLast in listOf(false, true)) listOf<() -> Array<String>?>({ null }, { throw IOException() }, { throw SecurityException() }).forEach { bad ->
            val kept = dirs.write("$hidden/a.jpg-1.tmp", "photo"); dirs.write("$folder/a.jpg-1.tmp", "photo"); dirs.write("photos/zoo/inspection-1/a.jpg-1.tmp", "photo")
            assertFalse(storage(dirs).clearLeftovers(listing(isLast, bad))); assertEquals(listOf(kept), dirs.root.walk().filter { it.isFile }.toList()); kept.parentFile.deleteRecursively()
        }
        dirs.write("$folder/a.jpg-1.tmp", "photo")
        listOf(OutOfMemoryError(), CancellationException()).forEach { error -> assertSame(error, assertFails { storage(dirs).clearLeftovers(list = { throw error }) }); assertSame(error, assertFails { storage(dirs).clearLeftovers { _, _ -> throw error } }) }
    }

    @Test fun `it waits for a running save`() = MediaTestDirs.use { dirs ->
        val file = dirs.write("$folder/a.jpg-1.tmp", "a running save"); val clean = thread(start = false) { storage(dirs).clearLeftovers() }
        PhotoImport(File(dirs.container, "other")) { _, _, _, _ ->
            clean.start(); repeat(500) { if (clean.state != Thread.State.BLOCKED) Thread.sleep(10) }
            PhotoIngestOutcome.Unavailable.also { assertEquals(Thread.State.BLOCKED to true, clean.state to file.isFile) }
        }.save("".byteInputStream(), PhotoTarget("room-1"))
        clean.join(10_000); assertFalse(file.exists())
    }
}
