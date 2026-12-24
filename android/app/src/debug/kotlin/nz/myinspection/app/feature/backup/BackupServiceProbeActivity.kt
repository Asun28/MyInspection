package nz.myinspection.app.feature.backup

import android.app.Activity
import android.os.Bundle
import android.util.Log
import kotlin.concurrent.thread

/** Debug-only: writes one log line each second, for the number of seconds in the extra, inside BackupService.during or, with the extra bare, without it. */
class BackupServiceProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val seconds = intent.getIntExtra("seconds", 90)
        val work = { for (second in 1..seconds) { Log.i("BACKUP-SERVICE-PROBE", "second $second of $seconds"); Thread.sleep(1000) } }
        val app = applicationContext
        thread { if (intent.getBooleanExtra("bare", false)) work() else BackupService.during(app, work); Log.i("BACKUP-SERVICE-PROBE", "end") }
    }
}
