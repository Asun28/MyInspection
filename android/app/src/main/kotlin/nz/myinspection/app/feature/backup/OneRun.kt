package nz.myinspection.app.feature.backup

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lets one run at a time use its password, and overwrites that password at the end of the run. [work] runs a block on a thread of its own.
 * [keep] runs a block while Android keeps the process for it, and gives that up before it returns.
 */
class OneRun(private val work: (() -> Unit) -> Unit, private val keep: (() -> Unit) -> Unit) {
    private val lock = Any()

    /** The password of the run that has not ended. Used only inside [lock], so that no refused start overwrites a password while a run uses it. */
    private var current: RunPassword? = null

    /**
     * Takes over [password] and returns true. While a run has not ended it returns false and closes [password], unless that run uses it.
     * A run calls [begin] at once, [body] inside [work] and [keep], and then once [end], with the result of [body], or with a failure
     * if [body] did not return. At [end], [password] is closed and [keep] has returned. A new run can start after [end], which must not throw.
     */
    fun <T> start(password: RunPassword, begin: () -> Unit, body: (RunPassword) -> T, end: (Result<T>) -> Unit): Boolean {
        synchronized(lock) {
            if (current != null) {
                if (current !== password) password.close() // The run that goes on still needs its own.
                return false
            }
            current = password
        }
        fun finish(result: Result<T>) {
            password.close()
            end(result)
            synchronized(lock) { current = null }
        }
        val taken = AtomicBoolean() // by the block or by a failure before it, so that the run ends once
        try {
            begin()
            work {
                if (!taken.compareAndSet(false, true)) return@work
                var result = Result.failure<T>(IllegalStateException("The body did not run."))
                try { keep { result = runCatching { body(password) } } } catch (_: Throwable) {} // A result that is there stays true.
                finish(result)
            }
        } catch (thrown: Throwable) { if (taken.compareAndSet(false, true)) finish(Result.failure(thrown)) }
        return true
    }
}
