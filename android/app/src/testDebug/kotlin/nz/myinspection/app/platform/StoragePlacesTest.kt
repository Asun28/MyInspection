package nz.myinspection.app.platform

import android.app.Activity
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.os.Environment
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tested part of the inventory in plans/local-data-erasure.md. It reads the compiled classes of the debug build, not their source.
 * A new line in [PLACES] says what the place holds. Its group says what `Delete all local data` does with it.
 */
class StoragePlacesTest {
    @Test
    fun `each class that asks Android for a place to keep data has a line in the inventory`() {
        val found = classesOfTheApp().flatMap(::places).groupBy({ it.first }, { it.second })
            .map { (type, methods) -> "$type ${methods.toSortedSet().joinToString(" ")}" }.toSortedSet()
        val listed = PLACES.trimIndent().lines().filterNot { it.isBlank() || it.startsWith("#") }.map { it.substringBefore(": ") }.toSet()
        val wrong = (found - listed).map { "new place, add its line and check that the erasure reaches it: $it" } + (listed - found).map { "line without a place in the code: $it" }
        assertEquals("", wrong.joinToString("\n"))
    }

    private fun classesOfTheApp(): List<ByteArray> {
        val output = File(AppStoragePolicy::class.java.protectionDomain.codeSource.location.toURI())
        return if (output.isDirectory) output.walk().filter { it.extension == "class" }.map { it.readBytes() }.toList()
        else ZipFile(output).use { zip -> zip.entries().toList().filter { it.name.endsWith(".class") }.map { zip.getInputStream(it).readBytes() } }
    }

    /** The class of [bytes] with each method of [OF_ANDROID] or [OTHERS] in its constant pool (JVMS 4.4). No call compiles without such an entry. */
    private fun places(bytes: ByteArray): List<Pair<String, String>> {
        val input = DataInputStream(bytes.inputStream()).apply { skipBytes(8) }
        val pool = arrayOfNulls<Any>(input.readUnsignedShort()); val methods = mutableListOf<Pair<Int, Int>>(); var i = 1
        while (i < pool.size) {
            when (val tag = input.readUnsignedByte()) {
                1 -> pool[i] = input.readUTF()
                5, 6 -> { input.skipBytes(8); i++ } // a long or a double takes two numbers
                7, 8, 16, 19, 20 -> pool[i] = input.readUnsignedShort()
                15 -> input.skipBytes(3)
                3, 4 -> input.skipBytes(4)
                else -> (input.readUnsignedShort() to input.readUnsignedShort()).let { pool[i] = it; if (tag == 10 || tag == 11) methods += it }
            }
            i++
        }
        fun className(index: Int) = pool[pool[index] as Int] as String
        input.skipBytes(2)
        val self = className(input.readUnsignedShort()).substringBefore('$').removePrefix("nz/myinspection/")
        return methods.mapNotNull { (owner, nameAndType) ->
            val (name, type) = (pool[nameAndType] as Pair<*, *>).let { pool[it.first as Int] as String to pool[it.second as Int] as String }
            val call = "${className(owner)}.$name"
            if (name + type in OF_ANDROID || listOf(name, className(owner), call, call + type).any(OTHERS::contains)) self to name else null
        }
    }

    private companion object {
        /** Every method of a context, an activity or Environment that gives a file, a folder, a preferences file or a database. A subclass has the same ones. */
        val OF_ANDROID = setOf(File::class.java, Array<File>::class.java, FileOutputStream::class.java, SharedPreferences::class.java, SQLiteDatabase::class.java)
            .let { kept -> (Activity::class.java.methods + Environment::class.java.methods).filter { it.returnType in kept } }
            .map { it.name + it.parameterTypes.joinToString("", "(", ")") { p -> p.descriptorString() } + it.returnType.descriptorString() }.toSet()

        /** The other ways to keep data, also outside of the app. An entry is a class with all its methods, one method, one method with its types, or a method name of any class. */
        val OTHERS = listOf("ContentResolver", "ContentProviderClient").flatMap { owner ->
            listOf("insert", "bulkInsert", "applyBatch", "update", "openOutputStream", "openFile", "openFileDescriptor", "openAssetFile", "openAssetFileDescriptor", "takePersistableUriPermission")
                .map { "android/content/$owner.$it" }
        } + setOf(
            "android/provider/DocumentsContract.createDocument", "android/provider/DocumentsContract.copyDocument", "android/provider/DocumentsContract.moveDocument",
            "android/provider/MediaStore\$Images\$Media.insertImage",
            "android/content/ClipboardManager.setPrimaryClip", "android/content/ClipboardManager.setText", "android/text/ClipboardManager.setText",
            "androidx/compose/ui/platform/ClipboardManager.setText", "androidx/compose/ui/platform/ClipboardManager.setClip", "androidx/compose/ui/platform/Clipboard.setClipEntry",
            "android/app/NotificationManager.notify", "android/app/NotificationManager.notifyAsPackage", "androidx/core/app/NotificationManagerCompat.notify", "startForeground",
            "androidx/work/ForegroundInfo.<init>", "androidx/work/WorkManager", "androidx/work/WorkManager\$Companion", "androidx/work/WorkContinuation",
            "android/app/AlarmManager", "androidx/core/app/AlarmManagerCompat", "android/app/job/JobScheduler",
            "java/security/KeyStore.getInstance", "java/security/KeyStore.setEntry", "java/security/KeyStore.setKeyEntry", "java/security/KeyStore.setCertificateEntry",
            "javax/crypto/KeyGenerator.getInstance", "javax/crypto/KeyGenerator.generateKey", "java/security/KeyPairGenerator.getInstance",
            "java/security/KeyPairGenerator.generateKeyPair", "java/security/KeyPairGenerator.genKeyPair", "app/cash/sqldelight/driver/android/AndroidSqliteDriver.<init>",
            // a temporary file without a folder of its own
            "java/nio/file/Files.createTempFile", "java/nio/file/Files.createTempDirectory", "java/io/File.createTempFile(Ljava/lang/String;Ljava/lang/String;)Ljava/io/File;",
        )

        const val PLACES = """
            # Android deletes the data of the app, and each of these with it
            app/platform/composition/AppDatabaseDriverKt <init>: the main database with its side files
            app/media/PhotoRuntimeStorage getFilesDir: photos, audio and their temporary files
            app/platform/composition/AppComposition getDatabasePath getFilesDir: the main database, which a restore replaces, and the report files
            app/feature/report/ReportLinks getFilesDir: the copies of reports for other apps
            app/feature/backup/BackupDetailsStore getSharedPreferences: the name and the counts of the last backup
            app/feature/backup/BackupAttemptStore getSharedPreferences: the name, the time and the end of the latest attempt at a backup
            app/feature/restore/RestoreMark getSharedPreferences: that the app ended its process for a restore
            app/feature/schedule/ReminderReceiptStoreKt getSharedPreferences: the reminders that were planned
            app/navigation/AppHostKt getSharedPreferences: the place of the user in each inspection
            app/feature/settings/defaults/CaptureDefaultsStore getSharedPreferences: a setting
            app/feature/settings/media/PhotoQualityPreferenceStore getSharedPreferences: a setting
            app/media/PhotoOrphanCleanupScheduler enqueueUniquePeriodicWork getInstance: a job, and the private database of WorkManager
            app/feature/schedule/WorkManagerReminderEnqueuePort enqueueUniqueWork getInstance: jobs with the id of a property
            app/feature/schedule/WorkManagerReminderQueryPort getInstance getWorkInfosForUniqueWork: reads the same jobs
            app/feature/schedule/AndroidReminderNotifierPort notify: reminders on the screen
            app/feature/backup/BackupService startForeground: the notification of a backup that runs, with a fixed text
            app/platform/AppStoragePolicy getNoBackupFilesDir: saved passwords, imports, backups and restores that did not finish
            app/platform/AndroidAppStorageEnvironment getDataDir getExternalFilesDir getNoBackupFilesDir: the folders of the line above, and the outer app folder. Android empties that one after the marker of the erasure is gone
            app/platform/AndroidSecretKeys generateKey getInstance: the keys of the saved passwords
            # Stays, because the user put it outside of the app
            app/feature/notice/NoticeScreensKt setPrimaryClip: a notice that the user copied
            app/export/backup/AndroidDocuments openFileDescriptor: a backup in a document that the user chose
            app/feature/backup/BackupDestinationKt takePersistableUriPermission: the right to that document
            app/skeleton/SkeletonScreenKt openOutputStream: a document that the user saved
            # Debug build only: probes, with test photos of the camera, in the folders, keys and permissions of the app
            app/export/pdf/AndroidPdfDeviceAcceptanceKt getExternalFilesDir
            app/platform/AppStorageProbeActivity getFilesDir
            app/platform/composition/ReportExportProbeActivity getCacheDir
            app/platform/composition/BackupProbeActivity getCacheDir getSharedPreferences insert openOutputStream
            app/platform/composition/TemplateAssetProbeActivity getDatabasePath
            app/platform/LocalSecretBoxLockedProbeReceiver getFilesDir
            app/platform/LocalSecretBoxProbeActivity getFilesDir
            app/platform/LockedChecks getInstance
            app/platform/ProbeChecks getDataDir getExternalFilesDir getExternalStorageDirectory getExternalStoragePublicDirectory getFilesDir getNoBackupFilesDir
            app/platform/SecretBoxChecks generateKey generateKeyPair getInstance
            app/spike/CameraGhostProbeKt getExternalFilesDir
            app/spike/PdfStressProbeKt getExternalFilesDir
            app/spike/SafProbe createDocument getSharedPreferences openOutputStream takePersistableUriPermission
        """
    }
}
