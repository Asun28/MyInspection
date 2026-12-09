package nz.myinspection.core.media

/**
 * The one segment guard of `MediaPaths` and `PdfArtifactPaths`. A segment is safe when it is not blank, holds
 * no `/` or `\`, and is not `.` or `..`. Each path object keeps its own namespace pattern; `MediaPaths` keeps
 * its property rule.
 */
internal object PathSegments {
    fun isSafe(value: String): Boolean =
        value.isNotBlank() && !value.contains('/') && !value.contains('\\') && value != "." && value != ".."

    fun requireSafe(name: String, value: String) {
        require(isSafe(value)) { "$name is not a safe path segment: $value" }
    }
}
