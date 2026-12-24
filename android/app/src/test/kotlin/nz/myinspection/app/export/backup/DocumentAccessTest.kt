package nz.myinspection.app.export.backup

import java.io.FileNotFoundException
import java.io.IOException
import kotlin.test.*
import nz.myinspection.app.export.backup.DocumentFailure.*

class DocumentAccessTest {
    /** Stands for ErrnoException, whose class in android.jar throws here. */
    private class SystemError(val name: String, message: String? = null, cause: Throwable? = null) : Exception(message, cause)
    private fun reason(thrown: Throwable) = documentFailure(thrown) { (it as? SystemError)?.name }
    private val full = "write failed: ENOSPC (No space left on device)"

    @Test fun `the first system error of the chain decides, whatever the messages say`() {
        for (name in listOf("ENOSPC", "EDQUOT")) assertEquals(FULL, reason(IOException("closed", SystemError(name))), name)
        for (name in listOf("EACCES", "EPERM")) assertEquals(ACCESS_DENIED, reason(IOException("closed", SystemError(name))), name)
        for (name in listOf("EIO", "unknown")) assertEquals(UNAVAILABLE, reason(IOException(full, SystemError(name, "ENOSPC"))), name)
        assertEquals(UNAVAILABLE, reason(SystemError("EIO", cause = SystemError("ENOSPC"))), "EIO above ENOSPC")
    }

    @Test fun `without a system error the text of one or a refused access decides`() {
        for (thrown in listOf(
            IOException(full), FileNotFoundException("/a/b: open failed: ENOSPC (No space left on device)"), IOException("closed", IOException(full)),
            IOException("ENOSPC"), IOException("EDQUOT"), IOException("Remote error: ENOSPC"), IOException("Remote error: $full"),
            IOException("ERROR", IOException("ENOSPC")), IOException("EIO", IOException("ENOSPC")), IOException("write failed: ERROR (Unknown)", IOException("ENOSPC")),
        )) assertEquals(FULL, reason(thrown), "$thrown")
        for (thrown in listOf(
            SecurityException("no access"), IOException(SecurityException()), FileNotFoundException("open failed: EACCES (Permission denied)"), IOException("EACCES"), IOException("EPERM"),
        )) assertEquals(ACCESS_DENIED, reason(thrown), "$thrown")
        assertEquals(FULL, documentFailure(IOException(full)), "the default of errorName finds no ErrnoException")
    }

    @Test fun `a file name with the text of an error and each other failure are UNAVAILABLE`() {
        for (message in listOf(
            "ENOSPC.mibk", "ENOSPC (1).mibk", "EACCES (1).mibk", "write failed: ENOSPC (1).mibk", "write failed: ENOSPC (1)", "write failed: ENOSPC (Copy) (1)",
            "my write failed: ENOSPC (Copy)", "/a/ENOSPC (1).mibk: open failed: ENOENT (No such file or directory)", "read failed: EIO (I/O error)", "", null,
        )) assertEquals(UNAVAILABLE, reason(FileNotFoundException(message)), message)
        assertEquals(UNAVAILABLE, reason(IOException("read failed: EIO (I/O error)", IOException("ENOSPC"))), "the text of EIO above ENOSPC")
        assertEquals(UNAVAILABLE, reason(IllegalStateException()))
    }
}
