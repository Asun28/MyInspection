package nz.myinspection.core.application

import nz.myinspection.core.phrase.LoadedPhraseLibrary
import nz.myinspection.core.phrase.PhraseLoader
import nz.myinspection.core.template.LoadedTemplate
import nz.myinspection.core.template.TemplateLoader
import java.io.IOException
import java.io.InputStream

/** Opens one packaged asset by plain file name; null when the package does not hold it. */
fun interface TemplateAssetSource {
    fun open(name: String): InputStream?
}

/** Why a packaged asset cannot be used. */
enum class AssetProblem { MISSING, INVALID, WRONG_VERSION }

/** One whitelisted asset and the type and version its file name states; a null type marks the phrase library. */
internal class PackagedAsset(val name: String, val type: String?, val version: Int)

/** The only names the reader opens. T6-TEMPLATES-REST adds the Ingoing, Exit and Annual templates here. */
internal val PACKAGED_ASSETS: List<PackagedAsset> = listOf(
    PackagedAsset("routine-v1.json", "ROUTINE", 1),
    PackagedAsset("routine-v2.json", "ROUTINE", 2),
    PackagedAsset("phrases-v1.json", null, 1),
)

internal sealed interface PackagedAssetRead {
    /** The templates in whitelist order, and the phrase library. */
    class Loaded(val templates: List<LoadedTemplate>, val phrases: LoadedPhraseLibrary) : PackagedAssetRead

    /** The first asset that cannot be used, and why. */
    data class Failed(val name: String, val problem: AssetProblem) : PackagedAssetRead
}

/**
 * Reads every whitelisted asset through [source] with the existing loaders. Stops at the first asset
 * that is absent, fails its loader, or declares a type or version other than its file name states.
 */
internal fun readPackagedAssets(source: TemplateAssetSource): PackagedAssetRead {
    val templates = mutableListOf<LoadedTemplate>()
    var phrases: LoadedPhraseLibrary? = null
    for (asset in PACKAGED_ASSETS) {
        val stream = source.open(asset.name) ?: return PackagedAssetRead.Failed(asset.name, AssetProblem.MISSING)
        // The loaders do not close their input, so the reader closes it here.
        val declared = try {
            stream.use { input ->
                if (asset.type == null) {
                    PhraseLoader.load(input).also { phrases = it }.let { null to it.library.version }
                } else {
                    TemplateLoader.load(input).also { templates += it }.let { it.template.type to it.template.version }
                }
            }
        } catch (e: IOException) {
            return PackagedAssetRead.Failed(asset.name, AssetProblem.INVALID)
        } catch (e: IllegalArgumentException) {
            // SerializationException and both validation exceptions are IllegalArgumentException.
            return PackagedAssetRead.Failed(asset.name, AssetProblem.INVALID)
        }
        if (declared != (asset.type to asset.version)) {
            return PackagedAssetRead.Failed(asset.name, AssetProblem.WRONG_VERSION)
        }
    }
    return PackagedAssetRead.Loaded(templates, checkNotNull(phrases) { "the whitelist holds no phrase library" })
}
