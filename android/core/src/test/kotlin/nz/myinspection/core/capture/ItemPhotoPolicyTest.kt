package nz.myinspection.core.capture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [computeMissingPhotos] under each [ItemPhotoPolicy] (card T2-CAP2-PHOTO-POLICY, plans/capture-2.md section 6).
 * The rooms are built by hand, as in CompletenessTest; no database.
 */
class ItemPhotoPolicyTest {

    private fun itemDef(stableId: String, photoRule: String? = null) =
        ItemDef(stableId = stableId, photoRule = photoRule, allowedStatuses = CaptureTestFixtures.RENTAL_STATUSES)

    private fun room(
        roomInstanceId: String,
        items: List<ItemDef>,
        recorded: Map<String, RecordedItem> = emptyMap(),
        roomPhotoCount: Int = 0,
        itemPhotoCounts: Map<String, Int> = emptyMap(),
    ) = RoomSnapshot(
        roomInstanceId = roomInstanceId, roomKey = "KITCHEN", displayLabel = "Kitchen",
        items = items, recordedItems = recorded, roomPhotoCount = roomPhotoCount, itemPhotoCounts = itemPhotoCounts,
    )

    private fun rec(status: String) = RecordedItem(status, note = "noted")

    /** The rooms of A1 and A2. The room photos are present, so only item gaps differ. */
    private val rooms = listOf(
        room(
            "room-1",
            items = listOf(
                itemDef("GOOD-ADV", PHOTO_RULE_ADVERSE_ONLY),
                itemDef("UNRECORDED", PHOTO_RULE_ADVERSE_ONLY),
                itemDef("NA", PHOTO_RULE_ADVERSE_ONLY),
                itemDef("GOOD-NORULE"),
            ),
            recorded = mapOf("GOOD-ADV" to rec("GOOD"), "NA" to rec("NOT_APPLICABLE"), "GOOD-NORULE" to rec("GOOD")),
        ),
        room(
            "room-2",
            items = listOf(
                itemDef("GOOD-PHOTO", PHOTO_RULE_ADVERSE_ONLY),
                itemDef("POOR-ADV", PHOTO_RULE_ADVERSE_ONLY),
                itemDef("PANORAMA", PHOTO_RULE_ROOM_PANORAMA),
            ),
            recorded = mapOf("GOOD-PHOTO" to rec("GOOD"), "POOR-ADV" to rec("POOR"), "PANORAMA" to rec("GOOD")),
            roomPhotoCount = 1,
            itemPhotoCounts = mapOf("GOOD-PHOTO" to 1),
        ),
    )

    @Test
    fun `every rated item reports each recorded applicable item without a photo, in room then definition order`() {
        val result = computeMissingPhotos("ROUTINE", rooms, ItemPhotoPolicy.EVERY_RATED_ITEM)
        assertEquals(
            listOf(
                MissingItemPhoto("room-1", "GOOD-ADV"),
                MissingItemPhoto("room-1", "GOOD-NORULE"),
                MissingItemPhoto("room-2", "POOR-ADV"),
            ),
            result.missingItemPhotos,
        )
    }

    @Test
    fun `every rated item skips an unrecorded, a NOT_APPLICABLE, a photographed and a room panorama item`() {
        val reported = computeMissingPhotos("ROUTINE", rooms, ItemPhotoPolicy.EVERY_RATED_ITEM).missingItemPhotos.map { it.stableId }
        assertEquals(emptyList(), reported.filter { it in setOf("UNRECORDED", "NA", "GOOD-PHOTO", "PANORAMA") })
    }

    @Test
    fun `every rated item under ANNUAL reports a NO_ISSUE item and skips a NOT_APPLICABLE item`() {
        val annual = room(
            "room-a",
            items = listOf(itemDef("NO-ISSUE", PHOTO_RULE_ADVERSE_ONLY), itemDef("NA")),
            recorded = mapOf("NO-ISSUE" to rec("NO_ISSUE"), "NA" to rec("NOT_APPLICABLE")),
        )
        val result = computeMissingPhotos("ANNUAL", listOf(annual), ItemPhotoPolicy.EVERY_RATED_ITEM)
        assertEquals(listOf(MissingItemPhoto("room-a", "NO-ISSUE")), result.missingItemPhotos)
    }

    @Test
    fun `adverse only and the default argument report only the adverse item with the adverse-only rule`() {
        val poorNoRule = room("room-3", items = listOf(itemDef("POOR-NORULE")), recorded = mapOf("POOR-NORULE" to rec("POOR")))
        val expected = listOf(MissingItemPhoto("room-2", "POOR-ADV"))
        assertEquals(expected, computeMissingPhotos("ROUTINE", rooms + poorNoRule, ItemPhotoPolicy.ADVERSE_ONLY).missingItemPhotos)
        assertEquals(expected, computeMissingPhotos("ROUTINE", rooms + poorNoRule).missingItemPhotos)
    }

    @Test
    fun `the room panorama gap is the same under both policies`() {
        val items = listOf(itemDef("PANORAMA", PHOTO_RULE_ROOM_PANORAMA))
        val recorded = mapOf("PANORAMA" to rec("GOOD"))
        val noPhoto = room("room-p", items, recorded, roomPhotoCount = 0)
        val onePhoto = room("room-p", items, recorded, roomPhotoCount = 1)
        for (policy in ItemPhotoPolicy.entries) {
            assertEquals(listOf(MissingRoomPhoto("room-p", "KITCHEN")), computeMissingPhotos("ROUTINE", listOf(noPhoto), policy).missingRoomPanoramas, "$policy")
            assertEquals(emptyList(), computeMissingPhotos("ROUTINE", listOf(onePhoto), policy).missingRoomPanoramas, "$policy")
        }
    }
}
