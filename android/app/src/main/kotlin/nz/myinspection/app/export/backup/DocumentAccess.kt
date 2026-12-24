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
    /** The document has content, so the app does not write into it. */
    NOT_EMPTY,
}

/** The system errors of calls on files, pipes and sockets. Another word that begins with E is no error. */
private const val KNOWN = "EPERM|ENOENT|EINTR|EIO|ENXIO|EBADF|EAGAIN|ENOMEM|EACCES|EBUSY|EEXIST|EXDEV|ENODEV|ENOTDIR|EISDIR|EINVAL|" +
    "ENFILE|EMFILE|EFBIG|ENOSPC|ESPIPE|EROFS|EPIPE|ENAMETOOLONG|ENOSYS|ELOOP|ENOTSUP|EOPNOTSUPP|ENETUNREACH|ECONNABORTED|ECONNRESET|" +
    "ENOTCONN|ETIMEDOUT|EHOSTUNREACH|ESTALE|EDQUOT|ECANCELED"

/** The text of an ErrnoException, with a path before it or not, or only the name of an error, which a pipe of Android puts after "Remote error".
 *  A file name such as "ENOSPC (1).mibk" is neither. */
private val ERROR_TEXT = Regex("""(?:.*: )?\w+ failed: ($KNOWN) \([A-Z][^()]*\)|(?:Remote error: )?(ENOSPC|EDQUOT|EACCES|EPERM)""")

/** [errorName] gives the name of the system error that an exception holds, or "unknown" if Android has no name for its number.
 *  Only without one do the messages count: another process sends no more. */
internal fun documentFailure(
    thrown: Throwable,
    errorName: (Throwable) -> String? = { (it as? ErrnoException)?.let { error -> OsConstants.errnoName(error.errno) ?: "unknown" } },
): DocumentFailure {
    val causes = generateSequence(thrown) { it.cause }.toList()
    val error = causes.firstNotNullOfOrNull(errorName)
        ?: causes.firstNotNullOfOrNull { ERROR_TEXT.matchEntire(it.message.orEmpty())?.run { groupValues[1] + groupValues[2] } }
    return when {
        error in setOf("ENOSPC", "EDQUOT") -> DocumentFailure.FULL
        error in setOf("EACCES", "EPERM") || causes.any { it is SecurityException } -> DocumentFailure.ACCESS_DENIED
        else -> DocumentFailure.UNAVAILABLE
    }
}
