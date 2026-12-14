package nz.myinspection.core.capture

import nz.myinspection.core.db.MyInspectionDatabase

/**
 * The photo policy that [InspectionRepository.createInspection] stored for [inspectionId].
 * An inspection created before schema v7 has no row and keeps [ItemPhotoPolicy.ADVERSE_ONLY].
 */
fun storedPhotoPolicy(db: MyInspectionDatabase, inspectionId: String): ItemPhotoPolicy =
    db.inspectionPhotoPolicyQueries.selectByInspection(inspectionId).executeAsOneOrNull()
        ?.let { ItemPhotoPolicy.valueOf(it) } ?: ItemPhotoPolicy.ADVERSE_ONLY
