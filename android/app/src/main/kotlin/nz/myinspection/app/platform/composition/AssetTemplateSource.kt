package nz.myinspection.app.platform.composition

import android.content.res.AssetManager
import java.io.FileNotFoundException
import java.io.InputStream
import nz.myinspection.core.application.TemplateAssetSource

/** The APK adapter of [TemplateAssetSource]: opens only templates/<plain name>; an absent asset is null. */
class AssetTemplateSource internal constructor(private val opener: (String) -> InputStream) : TemplateAssetSource {
    constructor(assets: AssetManager) : this(assets::open)

    // A name with a slash, a backslash or two dots is refused before anything opens.
    override fun open(name: String): InputStream? {
        require('/' !in name && '\\' !in name && ".." !in name) { "not a plain asset file name" }
        return try { opener("templates/$name") } catch (_: FileNotFoundException) { null }
    }
}
