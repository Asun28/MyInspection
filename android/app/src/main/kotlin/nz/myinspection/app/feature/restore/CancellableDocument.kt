package nz.myinspection.app.feature.restore

import java.io.*
import java.util.concurrent.*

/** How many bytes go from thread to thread at once: about one encrypted chunk of a backup, and what a pipe holds. */
private const val BUFFER_BYTES = 64 * 1024
/** How long a cancel can go unnoticed while the provider is silent. */
private const val STEP_MS = 100L

/** A document that a thread of its own opens, reads and closes. The app that provides a document can leave each of these calls without an answer, and nothing can end such a call.
 *  So the caller waits in steps, and after a cancel it gets an IOException. The thread ends when its call does. It holds only bytes of the document, and it writes nothing. */
class CancellableDocument private constructor(private val isCancelled: () -> Boolean) : InputStream() {
    private val thread = Executors.newSingleThreadExecutor { Thread(it, "restore-document").apply { isDaemon = true } }
    /** Used only on [thread]. */
    private var document: InputStream? = null
    /** [thread] fills it, never an array of the caller, who can be gone when a late answer comes. */
    private val buffer = ByteArray(BUFFER_BYTES)
    private var at = 0; private var end = 0

    override fun read(): Int = ByteArray(1).let { if (read(it, 0, 1) < 0) -1 else it[0].toInt() and 0xFF }
    override fun read(bytes: ByteArray, from: Int, count: Int): Int {
        if (isCancelled()) throw IOException("cancelled")
        if (count == 0) return 0
        while (at == end) {
            val read = answer(thread.submit(Callable { document!!.read(buffer) }))
            if (read < 0) return read
            at = 0; end = read
        }
        return minOf(count, end - at).also { buffer.copyInto(bytes, from, at, at + it); at += it }
    }
    /** After a cancel it does not wait for the close. */
    override fun close() { if (!thread.isShutdown) leave().let { if (!isCancelled()) answer(it) } }

    /** The document is closed as soon as the call that runs has ended, also if that call opens it. */
    private fun leave(): Future<*> = thread.submit(Callable { document?.close() }).also { thread.shutdown() }
    /** What the call gives, or the exception that it throws. The look at the cancel comes after the end of the call, so an answer after the cancel goes to nobody. */
    private fun <T> answer(call: Future<T>): T {
        while (true) {
            val isDone = call.isDone
            if (isCancelled()) throw IOException("cancelled")
            try { if (isDone) return call.get(); call.get(STEP_MS, TimeUnit.MILLISECONDS) } catch (_: TimeoutException) {} catch (failure: ExecutionException) { if (isDone) throw failure.cause!! }
        }
    }

    companion object {
        /** Null if [open] gives null. A cancel is final: [isCancelled] stays true until the caller has closed the document. */
        fun open(isCancelled: () -> Boolean, open: () -> InputStream?): InputStream? {
            val next = CancellableDocument(isCancelled); var isOpen = false
            try { isOpen = next.answer(next.thread.submit(Callable { open().also { next.document = it } != null })) } finally { if (!isOpen) next.leave() }
            return next.takeIf { isOpen }
        }
    }
}
