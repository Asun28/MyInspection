package nz.myinspection.app.feature.settings.defaults

import android.content.Context
import android.content.SharedPreferences
import nz.myinspection.core.defaults.CaptureDefaults
import nz.myinspection.core.defaults.CaptureDefaultsCodec
import nz.myinspection.core.defaults.DefaultsRead
import nz.myinspection.core.defaults.readCaptureDefaults

/** The stored Defaults registry (context/DESIGN.md): one preferences file that holds only the keys of CaptureDefaultsCodec. */
class CaptureDefaultsStore(private val sharedPreferences: SharedPreferences) {
    /** The stored defaults; a setting never stored reads its first value. A key or value that does not decode reads Failed. */
    fun read(): DefaultsRead = readCaptureDefaults { sharedPreferences.all.mapValues { (_, value) -> value as String } }

    /** Replaces the stored settings with [defaults] in one synchronous commit, and returns its result. Blocking. */
    fun write(defaults: CaptureDefaults): Boolean {
        val editor = sharedPreferences.edit().clear()
        CaptureDefaultsCodec.encode(defaults).forEach { (key, value) -> editor.putString(key, value) }
        return editor.commit()
    }

    companion object {
        private const val PREFERENCES_NAME = "capture_defaults"

        fun from(context: Context): CaptureDefaultsStore =
            CaptureDefaultsStore(context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE))
    }
}
