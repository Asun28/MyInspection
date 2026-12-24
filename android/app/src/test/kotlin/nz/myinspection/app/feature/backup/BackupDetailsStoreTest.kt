package nz.myinspection.app.feature.backup

import kotlin.test.*
import nz.myinspection.app.feature.settings.defaults.CaptureDefaultsStoreTest

/** The store on a map that plays the preferences file: a new store on the same map reads as a new process does. */
class BackupDetailsStoreTest {
    private val first = BackupDetails("receipt-1", 1_790_000_000_000, 12, "12 Sample Street.mibk")
    private val second = BackupDetails("receipt-2", 1_790_000_060_000, 13, null)
    private fun store(file: MutableMap<String, Any?>, succeed: Boolean = true) =
        BackupDetailsStore(CaptureDefaultsStoreTest().preferences(file, succeed = succeed))

    @Test fun `a new store reads the details of the last backup, and only for its receipt`() {
        val file = mutableMapOf<String, Any?>()
        assertNull(store(file).read(first.receiptId))
        for ((written, other) in listOf(first to second, second to first)) {
            assertTrue(store(file).write(written))
            assertEquals(listOf(written, null), listOf(written, other).map { store(file).read(it.receiptId) })
        }
    }

    @Test fun `a write whose commit fails returns false, and the earlier details stay`() {
        val file = mutableMapOf<String, Any?>()
        store(file).write(first)
        assertFalse(store(file, succeed = false).write(second))
        assertEquals(listOf(first, null), listOf(first, second).map { store(file).read(it.receiptId) })
    }

    @Test fun `a damaged file reads as no details, and the next write repairs it`() {
        val file = mutableMapOf<String, Any?>()
        store(file).write(first)
        val whole = file.toMap()
        for (key in whole.keys) for (bad in listOf(true, "x")) if (key != "document_name" || bad == true) {
            file[key] = bad
            assertNull(store(file).read(first.receiptId), "$key $bad")
            file.putAll(whole)
        }
        for (key in whole.keys - "document_name") {
            file.remove(key)
            assertNull(store(file).read(first.receiptId), "no $key")
            file.putAll(whole)
        }
        file["retired"] = 1
        assertTrue(store(file).write(second))
        assertEquals(setOf("receipt_id", "data_time_ms", "inspections"), file.filterValues { it != null }.keys)
        assertEquals(second, store(file).read(second.receiptId))
    }

    @Test fun `the text form shows no name, id or number`() {
        assertEquals("BackupDetails", "$first")
    }
}
