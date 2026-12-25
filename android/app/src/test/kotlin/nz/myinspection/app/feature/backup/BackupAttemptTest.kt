package nz.myinspection.app.feature.backup

import kotlin.test.*
import nz.myinspection.app.export.backup.BackupOutcome
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest

class BackupAttemptTest {
    private fun store(file: MutableMap<String, Any?>, succeed: Boolean = true) = BackupAttemptStore(CaptureDefaultsStoreTest().preferences(file, succeed = succeed))

    @Test fun `a new store reads the latest attempt, and a failed commit says so`() {
        val file = mutableMapOf<String, Any?>()
        assertNull(store(file).read())
        val first = BackupAttempt(1_790_000_000_000, "12 Sample Street.mibk")
        val others = BackupOutcome.entries.map { BackupAttempt(1_790_000_060_000, "$it.mibk", it, unfinished = false, filesStay = it == BackupOutcome.VERIFIED) }
        for (attempt in others + first + first.copy(documentName = null)) {
            assertTrue(store(file).write(attempt))
            assertEquals(attempt, store(file).read())
        }
        assertFalse(store(file, succeed = false).write(first))
        assertEquals("BackupAttempt", "$first", "the text form shows no name")
        assertEquals(listOf(BackupOutcome.INTERRUPTED, true, true), first.run { listOf(outcome, unfinished, filesStay) }, "what a process leaves that ends")
    }

    @Test fun `a file that does not decode, or that is verified and unfinished, reads as no attempt`() {
        val file = mutableMapOf<String, Any?>()
        store(file).write(BackupAttempt(1_790_000_000_000, "a.mibk"))
        val whole = file.toMap(); assertEquals(5, whole.size)
        for (key in whole.keys) for (bad in listOf(true, "x")) if (bad == true || key != "document_name") {
            file[key] = bad; assertNull(store(file).read(), "$key $bad"); file.putAll(whole)
        }
        for (key in whole.keys) { file.remove(key); assertEquals(key == "document_name", store(file).read() != null, "no $key"); file.putAll(whole) }
        file["outcome"] = "VERIFIED"; assertNull(store(file).read())
        file["unfinished"] = "false"; assertEquals(BackupOutcome.VERIFIED, store(file).read()?.outcome)
    }
}
