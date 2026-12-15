package nz.myinspection.core.defaults

import nz.myinspection.core.capture.ItemPhotoPolicy
import nz.myinspection.core.compliance.SUPPORTED_INSPECTION_TYPES

enum class CompareLayout { SIDE_BY_SIDE, STACKED }

/** `Ask each time` suggests no method. */
enum class DefaultDeliveryMethod { ASK_EACH_TIME, SMS, EMAIL, LETTER }

enum class DefaultReportFormat { PDF, HTML }

/** The seven settings of the Defaults registry (context/DESIGN.md), each with its first value. */
data class CaptureDefaults(
    val inspectionType: String = "ROUTINE",
    val photoPolicy: ItemPhotoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM,
    val rateOkOnPhoto: Boolean = true,
    val startWithCompare: Boolean = false,
    val compareLayout: CompareLayout = CompareLayout.SIDE_BY_SIDE,
    val deliveryMethod: DefaultDeliveryMethod = DefaultDeliveryMethod.ASK_EACH_TIME,
    val reportFormat: DefaultReportFormat = DefaultReportFormat.PDF,
) {
    init { require(inspectionType in SUPPORTED_INSPECTION_TYPES) { "unknown inspection type: $inspectionType" } }
}

/** The result of [readCaptureDefaults]. A failed read shows Try again and neither shows nor writes first values. */
sealed interface DefaultsRead {
    data class Loaded(val defaults: CaptureDefaults) : DefaultsRead
    data object Failed : DefaultsRead
}

/** The stored form: one string under a fixed key for each setting. :app keeps it in its preferences. */
object CaptureDefaultsCodec {
    fun encode(defaults: CaptureDefaults): Map<String, String> = mapOf(
        "inspection_type" to defaults.inspectionType,
        "photo_policy" to defaults.photoPolicy.name,
        "rate_ok_on_photo" to defaults.rateOkOnPhoto.toString(),
        "start_with_compare" to defaults.startWithCompare.toString(),
        "compare_layout" to defaults.compareLayout.name,
        "delivery_method" to defaults.deliveryMethod.name,
        "report_format" to defaults.reportFormat.name,
    )

    /** A setting that was never stored reads its first value. An unknown key or value throws. */
    fun decode(stored: Map<String, String>): CaptureDefaults {
        val unknown = stored.keys - FIRST.keys
        require(unknown.isEmpty()) { "unknown defaults keys: $unknown" }
        val v = FIRST + stored
        return CaptureDefaults(
            inspectionType = v.getValue("inspection_type"),
            photoPolicy = ItemPhotoPolicy.valueOf(v.getValue("photo_policy")),
            rateOkOnPhoto = v.getValue("rate_ok_on_photo").toBooleanStrict(),
            startWithCompare = v.getValue("start_with_compare").toBooleanStrict(),
            compareLayout = CompareLayout.valueOf(v.getValue("compare_layout")),
            deliveryMethod = DefaultDeliveryMethod.valueOf(v.getValue("delivery_method")),
            reportFormat = DefaultReportFormat.valueOf(v.getValue("report_format")),
        )
    }

    private val FIRST = encode(CaptureDefaults())
}

/** Reads the stored defaults. A store failure or a value that does not decode is [DefaultsRead.Failed]. */
fun readCaptureDefaults(readStored: () -> Map<String, String>): DefaultsRead =
    try {
        DefaultsRead.Loaded(CaptureDefaultsCodec.decode(readStored()))
    } catch (e: Exception) {
        DefaultsRead.Failed
    }
