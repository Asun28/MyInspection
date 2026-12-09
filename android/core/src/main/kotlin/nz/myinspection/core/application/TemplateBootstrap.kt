package nz.myinspection.core.application

import nz.myinspection.core.phrase.LoadedPhraseLibrary
import nz.myinspection.core.template.TemplateStore

/** Why the template catalog is unavailable: an asset problem, HASH_MISMATCH for installed bytes that differ, or MAINTENANCE. */
enum class CatalogProblem { MISSING, INVALID, WRONG_VERSION, HASH_MISMATCH, MAINTENANCE }

/** The installed templates a new inspection may use. Only a Ready catalog carries a template version id. */
sealed interface TemplateCatalog {
    /** [routineV2Id] is the Routine v2 id from TemplateStore.currentRoutineVersionId, the only id for a new Routine. */
    class Ready internal constructor(val routineV2Id: String, val phrases: LoadedPhraseLibrary) : TemplateCatalog

    /** [asset] cannot be used for [problem]; [asset] is null for MAINTENANCE. */
    data class Unavailable(val asset: String?, val problem: CatalogProblem) : TemplateCatalog
}

private fun AssetProblem.toCatalog(): CatalogProblem = when (this) {
    AssetProblem.MISSING -> CatalogProblem.MISSING
    AssetProblem.INVALID -> CatalogProblem.INVALID
    AssetProblem.WRONG_VERSION -> CatalogProblem.WRONG_VERSION
}

/**
 * Reads every packaged asset, then persists each template that has no active row of its type and version.
 * All rows of one run go into one transaction under the assembly gate. A read failure writes nothing.
 * An active row whose content_hash differs from the asset bytes returns HASH_MISMATCH for that asset and
 * rolls back every row of the run; the stored row stays as it is, because changed bytes need a new version.
 * The Routine version comes only from currentRoutineVersionId: never the highest number, never a v1 fallback.
 */
internal fun bootstrapTemplates(assembly: ApplicationAssembly, source: TemplateAssetSource): TemplateCatalog {
    val db = assembly.database
    val store = TemplateStore(db, assembly.ids, assembly.clock)
    val written = assembly.gatedWrite {
        when (val read = readPackagedAssets(source)) {
            is PackagedAssetRead.Failed -> TemplateCatalog.Unavailable(read.name, read.problem.toCatalog())
            is PackagedAssetRead.Loaded -> db.transactionWithResult<TemplateCatalog> {
                val installed = db.templateVersionQueries.selectActive().executeAsList()
                    .associate { (it.type to it.version) to it.content_hash }
                for (loaded in read.templates) {
                    val (type, version) = loaded.template.type to loaded.template.version
                    when (installed[type to version.toLong()]) {
                        null -> store.persist(loaded)
                        loaded.contentHash -> Unit
                        else -> rollback(TemplateCatalog.Unavailable(
                            PACKAGED_ASSETS.first { it.type == type && it.version == version }.name, CatalogProblem.HASH_MISMATCH))
                    }
                }
                val routineV2Id = checkNotNull(store.currentRoutineVersionId()) { "routine-v2.json loaded but not installed" }
                TemplateCatalog.Ready(routineV2Id, read.phrases)
            }
        }
    }
    return when (written) {
        is GatedWrite.Done -> written.value
        GatedWrite.Closed -> TemplateCatalog.Unavailable(null, CatalogProblem.MAINTENANCE)
    }
}

/** Installs the packaged templates once and returns the catalog; see [bootstrapTemplates]. */
fun ApplicationAssembly.templates(source: TemplateAssetSource): TemplateCatalog = bootstrapTemplates(this, source)
