package nz.myinspection.app.feature.settings.defaults

import android.content.SharedPreferences
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.defaults.CaptureDefaults
import nz.myinspection.core.defaults.CompareLayout
import nz.myinspection.core.defaults.DefaultDeliveryMethod
import nz.myinspection.core.defaults.DefaultReportFormat
import nz.myinspection.core.defaults.DefaultsRead

/** The defaults store on a map that plays the preferences file: a new store on the same map reads as a new process does. */
class CaptureDefaultsStoreTest {
    private inline fun <reified T> proxy(crossinline answer: (Method, Array<Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, m, a -> answer(m, a ?: emptyArray()) } as T

    /** Only getAll and edit exist; the editor applies clear and putString at commit, as SharedPreferences does. [commits] logs each commit result. */
    internal fun preferences(
        file: MutableMap<String, Any?>,
        commits: MutableList<Boolean> = mutableListOf(),
        succeed: Boolean = true,
    ): SharedPreferences = proxy { m, _ ->
        when (m.name) {
            "getAll" -> HashMap(file)
            "edit" -> {
                val puts = linkedMapOf<String, Any?>()
                var clear = false
                lateinit var editor: SharedPreferences.Editor
                editor = proxy { e, a ->
                    when (e.name) {
                        "clear" -> editor.also { clear = true }
                        "putString" -> editor.also { puts[a[0] as String] = a[1] }
                        "commit" -> succeed.also { commits += it; if (it && clear) file.clear(); if (it) file.putAll(puts) }
                        else -> error("unexpected Editor.${e.name}")
                    }
                }
                editor
            }
            else -> error("unexpected SharedPreferences.${m.name}")
        }
    }

    @Test
    fun `the seven settings are equal after a new store reads the same file`() {
        val file = mutableMapOf<String, Any?>()
        assertEquals(DefaultsRead.Loaded(CaptureDefaults()), CaptureDefaultsStore(preferences(file)).read())
        val chosen = CaptureDefaults("ANNUAL", ItemPhotoPolicy.ADVERSE_ONLY, rateOkOnPhoto = false, startWithCompare = true,
            CompareLayout.STACKED, DefaultDeliveryMethod.EMAIL, DefaultReportFormat.HTML)
        val commits = mutableListOf<Boolean>()
        assertTrue(CaptureDefaultsStore(preferences(file, commits)).write(chosen))
        assertEquals(listOf(true), commits)
        assertEquals(7, file.size)
        assertEquals(DefaultsRead.Loaded(chosen), CaptureDefaultsStore(preferences(file)).read())
    }

    @Test
    fun `a write whose commit fails returns false, and the stored settings stay`() {
        val file = mutableMapOf<String, Any?>()
        val commits = mutableListOf<Boolean>()
        assertFalse(CaptureDefaultsStore(preferences(file, commits, succeed = false)).write(CaptureDefaults(startWithCompare = true)))
        assertEquals(listOf(false), commits)
        assertEquals(DefaultsRead.Loaded(CaptureDefaults()), CaptureDefaultsStore(preferences(file)).read())
    }

    @Test
    fun `a stored key or value that does not decode reads Failed`() {
        for (bad in listOf("photo_policy" to "SOMETIMES", "rate_ok_on_photo" to true, "retired_key" to "x")) {
            assertEquals(DefaultsRead.Failed, CaptureDefaultsStore(preferences(mutableMapOf<String, Any?>(bad))).read(), "stored $bad")
        }
    }

    @Test
    fun `a write removes an unknown key, so the file reads Loaded again`() {
        val file = mutableMapOf<String, Any?>("retired_key" to "x")
        assertTrue(CaptureDefaultsStore(preferences(file)).write(CaptureDefaults()))
        assertEquals(DefaultsRead.Loaded(CaptureDefaults()), CaptureDefaultsStore(preferences(file)).read())
    }
}
