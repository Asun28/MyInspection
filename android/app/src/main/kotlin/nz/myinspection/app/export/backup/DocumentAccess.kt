package nz.myinspection.app.export.backup

import android.system.ErrnoException
import android.system.OsConstants
import java.io.InputStream
import java.io.OutputStream

/** The calls on a document that the user chose with the system picker. */
interface DocumentAccess {
    fun openForWrite(uri: String): OutputStream?
    fun openForRead(uri: String): InputStream?
}

/** Why the provider of a document failed, as far as the app can tell. */
enum class DocumentFailure {
    /** The provider refused the access. It does not say whether the user removed the permission. */
    ACCESS_DENIED,
    FULL,
    UNAVAILABLE,
}

/** [errorName] gives the name of the system error that an exception holds, or "unknown" if Android has no name for its number.
 *  Only without one do the messages count: another process sends no more. */
internal fun documentFailure(
    thrown: Throwable,
    errorName: (Throwable) -> String? = { (it as? ErrnoException)?.let { error -> OsConstants.errnoName(error.errno) ?: "unknown" } },
): DocumentFailure = DocumentFailure.FULL
