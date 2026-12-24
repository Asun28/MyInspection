package nz.myinspection.app.feature.backup

import android.content.SharedPreferences

data class BackupDetails(val receiptId: String, val dataTimeMs: Long, val inspections: Int, val documentName: String?)

/** A stub for the RED run: it reads empty details and stores nothing. */
class BackupDetailsStore(private val sharedPreferences: SharedPreferences) {
    fun read(receiptId: String): BackupDetails? = BackupDetails("", 0, 0, null)

    fun write(details: BackupDetails): Boolean = true
}
