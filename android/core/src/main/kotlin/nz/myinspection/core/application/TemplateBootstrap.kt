package nz.myinspection.core.application

import nz.myinspection.core.phrase.LoadedPhraseLibrary

/** Why the template catalog is unavailable. */
enum class CatalogProblem { MISSING, INVALID, WRONG_VERSION, MAINTENANCE }

sealed interface TemplateCatalog {
    class Ready internal constructor(val routineV2Id: String, val phrases: LoadedPhraseLibrary) : TemplateCatalog
    data class Unavailable(val asset: String?, val problem: CatalogProblem) : TemplateCatalog
}

/** RED stub. */
fun ApplicationAssembly.templates(source: TemplateAssetSource): TemplateCatalog =
    TemplateCatalog.Unavailable("", CatalogProblem.INVALID)
