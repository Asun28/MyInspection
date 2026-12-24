package nz.myinspection.app.feature.backup

class OneRun(private val work: (() -> Unit) -> Unit, private val keep: (() -> Unit) -> Unit) {
    fun <T> start(password: RunPassword, begin: () -> Unit, body: (RunPassword) -> T, end: (Result<T>) -> Unit): Boolean = true
}
