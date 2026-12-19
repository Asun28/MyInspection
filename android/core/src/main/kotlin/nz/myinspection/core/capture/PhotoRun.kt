package nz.myinspection.core.capture

/** One item of the photo run of a room: its stable id and whether it already has a rating. */
data class PhotoRunItem(val stableId: String, val rated: Boolean)
