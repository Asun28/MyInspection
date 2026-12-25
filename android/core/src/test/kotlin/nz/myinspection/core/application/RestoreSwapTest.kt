package nz.myinspection.core.application

import java.io.File
import kotlin.test.*
import nz.myinspection.core.application.RecoveryStatus.*
import nz.myinspection.core.application.RestoreEnd.*

/** The check opens the new database, so it leaves a side file beside it if the process ends in it or if it does not accept the data. */
internal fun SwapFixture.swap(space: Long = 512L * 1024 * 1024, accepts: () -> Boolean = { true }) = RestoreSwap(database, media, journal, disk, { if (space < 0) throw java.io.IOException("no answer") else space }, { work ->
    val side = File(database.path + "-journal")
    step("check begins") { assertEquals(run to NEW_DATA, work to live()); write(side, "own"); write(File(work, "schema.db"), "empty") }
    step("check ends") { accepts().also { if (it) side.delete() } }
}, listOf(staging, File(staging.parentFile, "backup")))

class RestoreSwapTest {
    private val ready: SwapFixture.() -> Unit = { prepare(File(journal, "ready")); staging.parentFile.mkdirs() }

    @Test fun `the data is wholly new or wholly old, wherever the process ends or an operation fails`() {
        fun SwapFixture.swap(last: RestoreEnd) = swap(if (last == LOW_STORAGE) 0 else 512L * 1024 * 1024) { last == RESTORED }
        for (last in RestoreEnd.entries) everyFault(ready, { swap(last) }) { status, task, case ->
            val entry = journal.list()!!.single()
            if ("null" in case) assertEquals(last, task.end, "without a fault")
            // The same start goes back if an operation after the sync of the rename to "run" fails, up to the answer of the check. Each other failure keeps the app closed, except a failed deletion after the end.
            val done = log.take(maxOf(at - 1, 0)); val begun = last != LOW_STORAGE && done.indexOf("rename ready") in 0 until done.lastIndexOf("sync restore-journal")
            val opens = "null" in case || "delete" in case || begun && "check ends" !in done && "ALL" !in case
            assertEquals(if ("PROCESS_ENDS" in case) null else if (opens) COMPLETED else PENDING, status, case)
            if (status == COMPLETED) assertEquals(entry to if (entry == "RESTORED") NEW_DATA else OLD_DATA, task.end?.name to live(), "$case: an app that opens has no open restore")
            if (entry != "RESTORED") assertTrue(texts(root).values.containsAll(OLD_DATA.values), "$case: the old data is there until the end")
            val next = if (entry in setOf("ready", last.name)) last else NOT_RESTORED
            endsWith(next, if (next == RESTORED) NEW_DATA else OLD_DATA, swap(last), case)
        }
    }

    @Test fun `data that cannot be used stays out of the live place`() {
        fun refused(end: RestoreEnd, swap: SwapFixture.() -> RestoreSwap, more: SwapFixture.() -> Unit = {}) = SwapFixture().use { phone ->
            phone.ready(); phone.more(); phone.endsWith(end, OLD_DATA, phone.swap(), "$end")
            assertEquals(listOf("rename ready"), phone.log.filter { it.startsWith("rename") })
        }
        refused(LOW_STORAGE, { swap(space = 512L * 1024 * 1024 - 1) }); refused(NOT_RESTORED, { swap(space = -1) })
        refused(NOT_RESTORED, { swap() }) { write(File(journal, "ready/other"), "x") }
        refused(NOT_RESTORED, { swap() }) { File(journal, "ready/media").deleteRecursively() }
        // The way back would take "old" for the old data, and the live photos or the live database for the new ones.
        for (name in listOf("media", "myinspection.db")) refused(NOT_RESTORED, { swap() }) { File(journal, "ready/$name").renameTo(File(journal, "ready/old")) }
        for (path in listOf("ready/media", "ready/media/photos")) for (target in listOf("run/old/media", "../../files/media"))
            refused(NOT_RESTORED, { swap() }) { File(journal, path).let { it.deleteRecursively(); link(it, File(journal, target).normalize()) } }
        SwapFixture().use { phone -> val other = File(phone.root, "no_backup/x"); phone.prepare(other); phone.journal.mkdirs(); link(File(phone.journal, "ready"), other) // The folder itself is a link.
            val task = phone.swap(); val before = phone.texts(other); val status = phone.start(task::run)
            assertEquals(listOf(COMPLETED, NOT_RESTORED, true, OLD_DATA, before), listOf(status, task.end, task.filesStay, phone.live(), phone.texts(other))) }
    }

    @Test fun `a check that throws puts the old data back, and it does not run again`(): Unit = SwapFixture().use { phone ->
        phone.ready(); phone.endsWith(NOT_RESTORED, OLD_DATA, phone.swap { throw IllegalStateException() }, "it throws")
        phone.endsWith(NOT_RESTORED, OLD_DATA, phone.swap { fail("it ran") }, "the next start")
    }

    @Test fun `a phone without data gets the data of the backup`(): Unit = SwapFixture().use { phone ->
        phone.ready(); phone.staging.parentFile.delete(); phone.media.deleteRecursively(); phone.database.parentFile.listFiles()!!.filter { "myinspection" in it.name }.forEach { it.delete() }
        phone.endsWith(RESTORED, NEW_DATA, phone.swap(), "no old data"); assertFalse("sync staging" in phone.log, "a folder that is absent is not synced")
    }
}
