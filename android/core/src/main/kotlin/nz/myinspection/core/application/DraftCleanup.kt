package nz.myinspection.core.application

import nz.myinspection.core.db.MyInspectionDatabase
import nz.myinspection.core.db.Photo

/** The counts that the discard dialog states (context/DESIGN.md, draft discard contract). */
data class DraftCounts(val ratings: Int, val photos: Int, val notes: Int)

/** Item rows as ratings (a row exists only once a status is set), active photos, and items whose note is not blank. */
fun draftCounts(db: MyInspectionDatabase, inspectionId: String): DraftCounts = db.transactionWithResult {
    val items = db.inspectionItemQueries.selectByInspection(inspectionId).executeAsList()
    DraftCounts(items.size, activePhotos(db, inspectionId).size, items.count { !it.note.isNullOrBlank() })
}

/** The active photos of [inspectionId], room and item photos alike, through its active room instances. */
internal fun activePhotos(db: MyInspectionDatabase, inspectionId: String): List<Photo> =
    db.roomInstanceQueries.selectByInspection(inspectionId).executeAsList().flatMap { db.photoQueries.selectByRoomInstance(it.id).executeAsList() }
