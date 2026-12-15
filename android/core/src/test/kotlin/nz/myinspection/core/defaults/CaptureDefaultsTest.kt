package nz.myinspection.core.defaults

import nz.myinspection.core.capture.ItemPhotoPolicy
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

/** The typed defaults store of the Defaults registry (context/DESIGN.md). */
class CaptureDefaultsTest {
    @Test fun `nothing stored reads the seven first values`() {
        val first = CaptureDefaults(
            inspectionType = "ROUTINE",
            photoPolicy = ItemPhotoPolicy.EVERY_RATED_ITEM,
            rateOkOnPhoto = true,
            startWithCompare = false,
            compareLayout = CompareLayout.SIDE_BY_SIDE,
            deliveryMethod = DefaultDeliveryMethod.ASK_EACH_TIME,
            reportFormat = DefaultReportFormat.PDF,
        )
        assertEquals(DefaultsRead.Loaded(first), readCaptureDefaults { emptyMap() })
    }

    @Test fun `every setting round-trips through the stored strings and a key never stored reads its first value`() {
        val changed = CaptureDefaults(
            inspectionType = "ANNUAL",
            photoPolicy = ItemPhotoPolicy.ADVERSE_ONLY,
            rateOkOnPhoto = false,
            startWithCompare = true,
            compareLayout = CompareLayout.STACKED,
            deliveryMethod = DefaultDeliveryMethod.LETTER,
            reportFormat = DefaultReportFormat.HTML,
        )
        assertEquals(
            mapOf(
                "inspection_type" to "ANNUAL", "photo_policy" to "ADVERSE_ONLY", "rate_ok_on_photo" to "false",
                "start_with_compare" to "true", "compare_layout" to "STACKED", "delivery_method" to "LETTER", "report_format" to "HTML",
            ),
            CaptureDefaultsCodec.encode(changed),
        )
        assertEquals(DefaultsRead.Loaded(changed), readCaptureDefaults { CaptureDefaultsCodec.encode(changed) })
        val choices = listOf("INGOING", "EXIT").map { CaptureDefaults(inspectionType = it) } +
            DefaultDeliveryMethod.entries.map { CaptureDefaults(deliveryMethod = it) }
        for (each in choices) assertEquals(DefaultsRead.Loaded(each), readCaptureDefaults { CaptureDefaultsCodec.encode(each) })
        assertEquals(
            DefaultsRead.Loaded(CaptureDefaults(startWithCompare = true)),
            readCaptureDefaults { mapOf("start_with_compare" to "true") },
        )
    }

    @Test fun `a store failure, an unknown value and an unknown key read Failed`() {
        assertEquals(DefaultsRead.Failed, readCaptureDefaults { throw IOException("disk") })
        assertEquals(DefaultsRead.Failed, readCaptureDefaults { mapOf("inspection_type" to "MOVE_OUT") })
        assertEquals(DefaultsRead.Failed, readCaptureDefaults { mapOf("rate_ok_on_photo" to "yes") })
        assertEquals(DefaultsRead.Failed, readCaptureDefaults { mapOf("report_format" to "DOCX") })
        assertEquals(DefaultsRead.Failed, readCaptureDefaults { mapOf("photo_for" to "EVERY_RATED_ITEM") })
        for (key in CaptureDefaultsCodec.encode(CaptureDefaults()).keys) {
            assertEquals(DefaultsRead.Failed, readCaptureDefaults { mapOf(key to "yes") }, key)
        }
    }
}
