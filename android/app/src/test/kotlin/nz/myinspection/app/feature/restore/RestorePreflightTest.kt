package nz.myinspection.app.feature.restore

import java.time.*
import kotlin.test.*
import nz.myinspection.core.application.*

class RestorePreflightTest {
    private val preflight = RestorePreflight(ZoneId.of("Pacific/Auckland"))
    private val checked = CheckedBackup.Ready(Instant.parse("2026-12-29T01:05:00Z").toEpochMilli(), RestoreNumbers(2, 3, 40), RestoreNumbers(4, 5, 60))

    @Test fun `the user reads what the backup is, and its numbers beside those of this device`() {
        assertEquals(listOf("File: a.mibk", "Backup made 29 December 2026, 14:05. Changes saved while that backup ran may not be in it", "All app data, format 1"), preflight.backup(RestoreRun.State.Ready(checked, "a.mibk")))
        assertEquals(listOf("Properties: 2 in the backup, 4 on this device", "Inspections: 3 in the backup, 5 on this device", "Photo files: 40 in the backup, 60 on this device",
            "The app counted the data of this device when it checked the backup"), preflight.numbers(checked))
    }

    @Test fun `only the word RESTORE confirms, and the page says what the restore does`() {
        assertEquals(listOf("RESTORE", " RESTORE", "RESTORE "), listOf("", "RESTOR", "restore", "RESTORE", " RESTORE", "RESTORE ", "RESTORE IT").filter(preflight::isConfirmed))
        assertTrue(preflight.isConfirmed(java.nio.CharBuffer.wrap("RESTORE ")), "the entry of a field is no String")
        assertEquals(listOf("The restore deletes the records and photos on this device and puts those of the backup in their place",
            "Records and photos that are not in the backup are lost. This cannot be undone", "Settings and report PDFs are not in the backup. Both stay on this device",
            "The app no longer opens the report PDFs that it made before the restore. For an inspection in the backup, you can generate the report again on the page of its property",
            "The restore needs 540 MB of free space", "The app has copied the backup, so the restore works without the provider of the file", "The app closes for the restore. Open it again if it does not open by itself"), RestorePreflight.EFFECTS)
        assertEquals(listOf("Back up current data first", "Replace records and photos on this device", "Type RESTORE to confirm", "Restore in progress"),
            listOf(RestorePreflight.BACK_UP_FIRST, RestorePreflight.REPLACE, RestorePreflight.TYPE_THE_WORD, RestorePreflight.IN_PROGRESS))
    }
}
