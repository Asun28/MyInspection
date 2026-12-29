package nz.myinspection.app.export.backup

import android.content.ContentResolver
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream

/** The documents of Android. The app got the permission for each one with the answer of the picker. */
class AndroidDocuments(private val resolver: ContentResolver) : DocumentAccess {
    override fun openForRead(uri: String): InputStream? = resolver.openInputStream(Uri.parse(uri))

    /** Empties the document. The close of a local file returns only after its bytes are on the storage. Android refuses the sync of a pipe, or of a file
     *  that another app serves through callbacks, with EINVAL. That is no failure of the document. */
    override fun openForWrite(uri: String): OutputStream? {
        val document = resolver.openFileDescriptor(Uri.parse(uri), "wt") ?: return null
        return SyncedStream(ParcelFileDescriptor.AutoCloseOutputStream(document)) {
            try { Os.fsync(document.fileDescriptor) } catch (refused: ErrnoException) { if (refused.errno != OsConstants.EINVAL) throw refused }
        }
    }
}

/** Runs [sync] once, just before it closes [out]. A failed sync is the failure of the close, and [out] is closed all the same. */
internal class SyncedStream(out: OutputStream, private val sync: () -> Unit) : FilterOutputStream(out) {
    private var isClosed = false

    /** The inherited one would write each byte alone. */
    override fun write(bytes: ByteArray, from: Int, count: Int) = out.write(bytes, from, count)

    override fun close() {
        if (isClosed) return
        isClosed = true
        out.use { sync() }
    }
}
