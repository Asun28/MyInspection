package nz.myinspection.app.feature.backup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import java.time.Instant
import java.time.ZoneId
import kotlin.test.*

class BackupDestinationTest {
    private fun form(second: String = "a") = BackupPasswordForm().apply { entered.setTextAndPlaceCursorAtEnd("a"); repeated.setTextAndPlaceCursorAtEnd(second) }

    @Test fun `the file name has the date and the time of the place of the user`() {
        fun name(moment: String, zone: String) = backupFileName(Instant.parse(moment).toEpochMilli(), ZoneId.of(zone))
        assertEquals("myinspection-backup-20261229-0905.mibk", name("2026-12-28T20:05:00Z", "Pacific/Auckland"))
        assertEquals("myinspection-backup-20261229-2005.mibk", name("2026-12-29T20:05:00Z", "UTC"))
    }

    @Test fun `only an address that is known to name an outer folder of the app is refused`() {
        fun refused(id: String, provider: String = "com.android.externalstorage.documents") = isInAppFolder("content://$provider/document/$id", "nz.myinspection.app")
        val inside = "primary%3AAndroid%2Fmedia%2Fnz.myinspection.app%2Fa.mibk"
        for (id in listOf(inside, "1A2B-3C4D%3AAndroid%2Fdata%2Fnz.myinspection.app%2Ffiles%2Fa.mibk", "primary%3Aandroid%2FMedia%2FNZ.myinspection.app%2Fa.mibk",
            "primary%3AAndroid%2Fmedia%2Fnz.myinspection.app")) assertTrue(refused(id), id)
        for (id in listOf("primary%3ADownload%2FAndroid%2Fmedia%2Fnz.myinspection.app%2Fa.mibk", "home%3AAndroid%2Fmedia%2Fnz.myinspection.app%2Fa.mibk",
            "primary%3AAndroid%2Fmedia%2Fnz.myinspection.app2%2Fa.mibk", "primary%3AAndroid%2Fmedia%2Fnz-myinspection-app%2Fa.mibk",
            "primary%3AAndroid%2Fobb%2Fnz.myinspection.app%2Fa.mibk", "Android%2Fmedia%2Fnz.myinspection.app%2Fa.mibk", "%3AAndroid%2Fmedia%2Fnz.myinspection.app%2Fa.mibk",
            inside.replace("%2F", "%252F"), inside.replace("%2F", "/"), "$inside%")) assertFalse(refused(id), id)
        for (provider in listOf("com.example.files", "com.android.providers.downloads.documents", "com.android.externalstorage.documents.example"))
            assertFalse(refused(inside, provider), provider)
    }

    @Test fun `one tap opens one picker until its answer is handled`() {
        val one = OnePicker(); var opened = 0
        fun tap() = one.open { opened++ }
        tap(); tap(); assertEquals(1, opened, "a second tap before the answer"); one.answered(); tap(); assertEquals(2, opened)
        one.answered(); assertFailsWith<IllegalStateException> { one.open { error("no app") } }; tap(); assertEquals(3, opened, "no picker opened")
    }

    @Test fun `a start gives the password once, and each refusal has its reason and its text`() {
        val given = mutableListOf<String>()
        fun start(form: BackupPasswordForm, inAppFolder: Boolean = false, accepted: Boolean = true) =
            startBackup(inAppFolder, form) { taken -> given += taken.use { String(it.characters) }; accepted }
        fun entries(form: BackupPasswordForm) = listOf("${form.entered.text}", "${form.repeated.text}")
        val form = form()
        assertEquals(StartProblem.APP_FOLDER, start(form, inAppFolder = true)); assertEquals(listOf("a", "a"), entries(form))
        assertNull(start(form)); assertEquals(listOf("", ""), entries(form)); assertEquals(StartProblem.NO_PASSWORD, start(form))
        val different = form(second = "b")
        assertEquals(StartProblem.NO_PASSWORD, start(different)); assertEquals(listOf("a", "b"), entries(different))
        val late = form()
        assertEquals(StartProblem.BUSY, start(late, accepted = false)); assertEquals(listOf("", ""), entries(late))
        assertEquals(listOf("a", "a"), given)
        assertEquals(listOf("No backup started. Android deletes this folder when you remove the app or delete its data. Choose another folder",
            "No backup started. Enter the same password in both fields", "No backup started, because another one was not finished. Enter the password again", "No backup started. Android found no app that can make a new file"),
            StartProblem.entries.map(BackupTexts::start))
        for (name in listOf(null, " ")) assertEquals("The app has no record that this attempt wrote to the file you chose. If that file is empty, you can delete it", BackupTexts.unused(name))
    }
}
