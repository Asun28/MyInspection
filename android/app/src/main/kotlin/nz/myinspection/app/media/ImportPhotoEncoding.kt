package nz.myinspection.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.OutputStream
import nz.myinspection.core.media.ImportBounds
import nz.myinspection.core.media.ImportBoundsResult
import nz.myinspection.core.media.PhotoQualityProfile
import nz.myinspection.core.report.importing.commit.ImportPhotoEncoder

/** The encoder refused a source: it is over the memory budget or it does not decode. It wrote nothing. */
class ImportPhotoRejected(message: String) : RuntimeException(message)

/** The bitmap steps of one encode; the JVM test fakes them. bounds gives a size of 0 or less when unreadable. */
internal interface ImportBitmapOps<B : Any> {
    fun bounds(source: File): Pair<Int, Int>
    fun orientation(source: File): Int
    fun decode(source: File, sampleSize: Int): B?
    fun bake(bitmap: B, orientation: Int): B
    fun scale(bitmap: B, profile: PhotoQualityProfile): B
    fun compress(bitmap: B, profile: PhotoQualityProfile, output: OutputStream)
    fun recycle(bitmap: B)
}

internal object AndroidBitmapOps : ImportBitmapOps<Bitmap> {
    override fun bounds(source: File) = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        .also { BitmapFactory.decodeFile(source.path, it) }.let { it.outWidth to it.outHeight }
    override fun orientation(source: File) = PhotoExifReader.readOrientation(source)
    override fun decode(source: File, sampleSize: Int): Bitmap? =
        BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    override fun bake(bitmap: Bitmap, orientation: Int) = PhotoOrientationBaker.bake(bitmap, orientation)
    override fun scale(bitmap: Bitmap, profile: PhotoQualityProfile) = PhotoBitmapScaler.scaleDown(bitmap, profile)
    override fun compress(bitmap: Bitmap, profile: PhotoQualityProfile, output: OutputStream) =
        PhotoJpegEncoder(profile).encodeInto(bitmap, output)
    override fun recycle(bitmap: Bitmap) = bitmap.recycle()
}

/** Encodes an imported image with the new-asset steps of PhotoImportPipeline: the bounds check comes before decode. */
class ImportPhotoJpegEncoder internal constructor(
    private val profile: PhotoQualityProfile,
    private val budgetBytes: () -> Long,
    private val ops: ImportBitmapOps<*>,
) : ImportPhotoEncoder {
    /** Reads the memory budget at each encode, as the import pipeline does for each photo. */
    constructor(profile: PhotoQualityProfile) : this(profile, { PhotoMemoryBudget.transientBytes() }, AndroidBitmapOps)

    override fun encode(source: File, output: OutputStream) = ops.encodeWith(source, output)

    private fun <B : Any> ImportBitmapOps<B>.encodeWith(source: File, output: OutputStream) {
        val (width, height) = bounds(source)
        val orientation = orientation(source)
        val sample = ImportBounds.sampleSize(width, height, profile)
        val result = ImportBounds.check(width, height, budgetBytes(), profile, orientation, sample)
        if (result !is ImportBoundsResult.Accepted) throw ImportPhotoRejected("import photo rejected: $result")
        var decoded: B? = null
        var baked: B? = null
        var scaled: B? = null
        try {
            decoded = decode(source, sample) ?: throw ImportPhotoRejected("import photo does not decode: ${width}x$height")
            baked = bake(decoded, orientation)
            scaled = scale(baked, profile)
            compress(scaled, profile, output)
        } finally {
            // bake and scale return their input when they have nothing to do: recycle each distinct bitmap once.
            if (decoded != null) recycle(decoded)
            if (baked != null && baked !== decoded) recycle(baked)
            if (scaled != null && scaled !== baked) recycle(scaled)
        }
    }
}
