package nz.myinspection.app.platform.composition

import android.app.Activity
import android.os.Bundle
import android.util.Log
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nz.myinspection.core.application.ReportExports
import nz.myinspection.core.application.TemplateCatalog
import nz.myinspection.core.capture.InspectionRepository
import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.template.TemplateStore

/**
 * Debug-only device probe: composes through the production [AssetTemplateSource] on a probe database, starts one
 * Routine inspection for a made-up property, reads Routine v1 and v2 back, composes again, deletes the probe database
 * and logs one TEMPLATE-PROBE line, with the journal mode and synchronous level of the app driver. It never opens the
 * production database. With the extra transaction=true it runs [startTransactionProbe] instead.
 */
class TemplateAssetProbeActivity : Activity() {
    private var driver: AndroidSqliteDriver? = null
    private var database: MyInspectionDatabase? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("transaction", false)) return startTransactionProbe()
        deleteDatabase(PROBE_DATABASE)
        var result = try { probe() } catch (failure: Throwable) { "error=${failure.javaClass.name}" }
        try {
            driver?.close()
        } catch (failure: Throwable) {
            result = "closeError=${failure.javaClass.name}"
        } finally {
            deleteDatabase(PROBE_DATABASE)
        }
        // A probe database file, journal or WAL left behind replaces the receipt.
        if (databaseList().any { it.startsWith(PROBE_DATABASE) }) result = "cleanup=ProbeDatabaseRemains"
        Log.i(TAG, "${TAG}_$result")
        finish()
    }

    private fun probe(): String {
        val source = AssetTemplateSource(assets)
        val open = {
            MyInspectionDatabase(appDatabaseDriver(applicationContext, PROBE_DATABASE).also { driver = it }).also { database = it }
        }
        fun compose() = AppComposition.compose(emptyList(), open, source, { false }, { ReportExports { _, _, _ -> error("no export here") } }, { backupRun(applicationContext, it, getDatabasePath(PROBE_DATABASE)) }, { restoreRun(applicationContext, it, getDatabasePath(PROBE_DATABASE)) })
        val first = when (val result = compose()) {
            is CompositionResult.Maintenance -> return "composition=Maintenance_task=${result.task}"
            is CompositionResult.Ready -> result.services.templates
        }
        if (first is TemplateCatalog.Unavailable) return "catalog=Unavailable_asset=${first.asset}_problem=${first.problem}"
        check(first is TemplateCatalog.Ready)
        val db = checkNotNull(database)
        val now = System.currentTimeMillis()
        db.propertyQueries.insert(PROPERTY_ID, "1 Example Probe Road, Testville", "RENTAL", 0, now, now)
        val created = InspectionRepository(db).createInspection("ROUTINE", PROPERTY_ID, null, first.routineV2Id, now)
        val started = db.inspectionQueries.selectById(created.inspectionId).executeAsOne().template_version_id
        val versions = db.templateVersionQueries.selectActive().executeAsList()
        val v1Id = versions.single { it.type == "ROUTINE" && it.version == 1L }.id
        val store = TemplateStore(db)
        val v1Items = store.read(v1Id)?.items?.size
        val v2Items = store.read(first.routineV2Id)?.items?.size
        checkNotNull(driver).close()
        val second = (compose() as? CompositionResult.Ready)
            ?.services?.templates
        val rowsAfter = checkNotNull(database).templateVersionQueries.selectActive().executeAsList().size
        val unchanged = second is TemplateCatalog.Ready && second.routineV2Id == first.routineV2Id &&
            rowsAfter == versions.size
        return "catalog=Ready_v1Items=${v1Items}_v2Items=${v2Items}_phrases=${first.phrases.library.phrases.size}" +
            "_routineStarted=${started == first.routineV2Id}_secondRunUnchanged=$unchanged" +
            checkNotNull(database).transactionWithResult { "_journal=${pragma("journal_mode")}_sync=${pragma("synchronous")}" }
    }

    /** Read inside a transaction, so the write connection answers. */
    private fun pragma(name: String): String? =
        checkNotNull(driver).executeQuery(null, "PRAGMA $name", { it.next(); QueryResult.Value(it.getString(0)) }, 0).value

    private companion object {
        const val TAG = "TEMPLATE-PROBE"
        const val PROBE_DATABASE = "probe-template-assets.db"
        const val PROPERTY_ID = "probe-property-00000001"
    }
}
