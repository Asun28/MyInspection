package nz.myinspection.app.feature.backup

class BackupService {
    companion object {
        internal fun between(before: List<() -> Unit>, after: List<() -> Unit>, work: () -> Unit) {
            work()
        }
    }
}
