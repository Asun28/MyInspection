package nz.myinspection.app.export.backup

import java.io.FilterOutputStream
import java.io.OutputStream

/** Runs [sync] once, just before it closes [out]. A failed sync is the failure of the close, and [out] is closed all the same. */
internal class SyncedStream(out: OutputStream, private val sync: () -> Unit) : FilterOutputStream(out)
