package nz.myinspection.app.feature.backup

import android.content.Context
import android.content.SharedPreferences

/**
 * What the receipt [receiptId] does not hold about its backup. [dataTimeMs] is the start of the run. The user can put an
 * address or a name into [documentName], so the text form leaves everything out. It is null if the provider gave no name.
 */
data class BackupDetails(val receiptId: String, val dataTimeMs: Long, val inspections: Int, val documentName: String?) {
    override fun toString(): String = "BackupDetails"
}

/** The details of the last verified backup, in one private preferences file. Blocking: call it off the main thread. */
class BackupDetailsStore(private val sharedPreferences: SharedPreferences) {
    /** The details of the backup with the receipt [receiptId], or null: nothing is stored, it does not decode, or it is about another backup. */
    fun read(receiptId: String): BackupDetails? = try {
        val stored = sharedPreferences.all
        BackupDetails(
            receiptId = stored[RECEIPT] as String,
            dataTimeMs = (stored[DATA_TIME] as String).toLong(),
            inspections = (stored[INSPECTIONS] as String).toInt(),
            documentName = stored[NAME] as String?,
        ).takeIf { it.receiptId == receiptId }
    } catch (_: Exception) {
        null
    }

    /** Replaces the stored details in one synchronous commit, and returns its result. Call it after the backup was verified. */
    fun write(details: BackupDetails): Boolean = sharedPreferences.edit().clear()
        .putString(RECEIPT, details.receiptId)
        .putString(DATA_TIME, details.dataTimeMs.toString())
        .putString(INSPECTIONS, details.inspections.toString())
        .putString(NAME, details.documentName)
        .commit()

    companion object {
        private const val PREFERENCES_NAME = "last_backup"
        private const val RECEIPT = "receipt_id"
        private const val DATA_TIME = "data_time_ms"
        private const val INSPECTIONS = "inspections"
        private const val NAME = "document_name"

        fun from(context: Context): BackupDetailsStore =
            BackupDetailsStore(context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE))
    }
}
