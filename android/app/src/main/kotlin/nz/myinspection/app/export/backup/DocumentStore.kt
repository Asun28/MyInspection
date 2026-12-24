package nz.myinspection.app.export.backup

import java.io.*
import nz.myinspection.core.media.archive.*

/** Keeps the archive of one run in one document, and never deletes it. A provider can throw any exception; the callers of a store expect an IOException. */
internal class DocumentStore(private val access: DocumentAccess) : ArchiveStore {
    /** The first failure that the provider reported. It stays null if the archive could not be made. */
    var failure: DocumentFailure? = null; private set
    /** True from just before the document is opened for writing, so it can hold a part of an archive. */
    var attempted = false; private set

    override fun <T> write(target: ArchiveIdentity, producer: (OutputStream) -> T): WrittenArchive<T> {
        val uri = target.objectRef!!
        // The picker also returns a file that exists, for example an older backup. Only its content shows that.
        read(uri).use { if (it.read() != -1) fail(DocumentFailure.NOT_EMPTY) }
        attempted = true // also if the next call fails, because it can have changed the document
        val document = watch { access.openForWrite(uri) }
        val out = object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()))
            override fun write(bytes: ByteArray, from: Int, count: Int) = watch { document.write(bytes, from, count) }
            override fun flush() = watch { document.flush() }
            override fun close() = watch { document.close() }
        }
        val archive = try { producer(out) } catch (first: Throwable) {
            try { document.close() } catch (_: Exception) {} // only the first failure counts, and it can be one of the app
            throw first
        }
        out.close()
        return WrittenArchive(target, archive)
    }

    override fun reopen(written: ArchiveIdentity) = ArchiveReadback(written, null, read(written.objectRef!!))

    private fun read(uri: String): InputStream {
        val document = watch { access.openForRead(uri) }
        return object : InputStream() {
            override fun read() = watch { document.read() }
            override fun read(bytes: ByteArray, to: Int, count: Int) = watch { document.read(bytes, to, count) }
            override fun close() = watch { document.close() }
        }
    }

    private fun <T : Any> watch(call: () -> T?): T =
        try { call() } catch (thrown: Exception) { fail(documentFailure(thrown)) } ?: fail(DocumentFailure.UNAVAILABLE)

    /** The exception of the provider is left out, because its message can name the file. */
    private fun fail(reason: DocumentFailure): Nothing { failure = failure ?: reason; throw IOException("document: $failure") }
}
