package nz.myinspection.app.export.backup

import java.io.*
import nz.myinspection.core.media.archive.*

/** RED stub: writes into memory, reads back nothing and reports nothing. */
internal class DocumentStore(@Suppress("unused") private val access: DocumentAccess) : ArchiveStore {
    val failure: DocumentFailure? = null
    val attempted = false

    override fun <T> write(target: ArchiveIdentity, producer: (OutputStream) -> T): WrittenArchive<T> =
        WrittenArchive(target, producer(ByteArrayOutputStream()))

    override fun reopen(written: ArchiveIdentity) = ArchiveReadback(written, null, ByteArrayInputStream(ByteArray(0)))
}
