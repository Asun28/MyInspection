package nz.myinspection.app.feature.restore

import java.io.*

/** Test commit: the final signatures, and the document itself. */
class CancellableDocument private constructor() : InputStream() {
    override fun read(): Int = -1

    companion object {
        fun open(isCancelled: () -> Boolean, open: () -> InputStream?): InputStream? = open()
    }
}
