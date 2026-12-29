package nz.myinspection.app.feature.backup

import java.time.ZoneId

fun backupFileName(ms: Long, zone: ZoneId): String = ""

fun isInAppFolder(address: String, packageName: String): Boolean = false

enum class StartProblem { APP_FOLDER, NO_PASSWORD, BUSY }

fun startBackup(isInAppFolder: Boolean, form: BackupPasswordForm, start: (RunPassword) -> Boolean): StartProblem? = null
