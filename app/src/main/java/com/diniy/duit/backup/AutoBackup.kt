package com.diniy.duit.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.diniy.duit.DuitApplication
import com.diniy.duit.security.AndroidKeyStoreSecretProtector
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Automatic encrypted backups to a folder the user picks with Android's own folder picker. Google Drive (and any
 * other cloud or local storage app that offers folders) appears there, so no Google Cloud project, OAuth client or
 * duit. server is involved, and nothing is uploaded unless the user chooses a cloud folder.
 * Files are the same AES-256-GCM .duitbackup files as manual backups. The backup password is kept only on this
 * device, sealed with an Android Keystore key, so scheduled runs can encrypt without asking.
 */
object AutoBackup {
    private const val PREFS = "duit_auto_backup"
    private const val WORK = "duit_auto_backup"
    private const val PREFIX = "duit-auto-"
    private const val EXT = ".duitbackup"
    private val protector by lazy { AndroidKeyStoreSecretProtector("duit_auto_backup_password_v1") }

    data class Settings(val folderUri: Uri?, val enabled: Boolean, val everyDays: Int, val keep: Int, val lastSuccessMs: Long, val lastError: String?)
    data class BackupFile(val name: String, val documentUri: Uri, val sizeBytes: Long, val modifiedMs: Long)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun settings(c: Context): Settings = prefs(c).let { p ->
        Settings(p.getString("folder", null)?.let(Uri::parse), p.getBoolean("enabled", false), p.getInt("every", 1), p.getInt("keep", 10),
            p.getLong("lastOk", 0L), p.getString("lastError", null))
    }

    /** Keeps read/write access to the picked folder across restarts. */
    fun setFolder(c: Context, tree: Uri) {
        c.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        prefs(c).edit().putString("folder", tree.toString()).apply()
    }

    fun enable(c: Context, password: CharArray, everyDays: Int, keep: Int) {
        require(password.size >= 8) { "Use at least 8 characters" }
        require(settings(c).folderUri != null) { "Choose a folder first" }
        prefs(c).edit().putString("pw", protector.seal(String(password))).putBoolean("enabled", true)
            .putInt("every", everyDays.coerceIn(1, 30)).putInt("keep", keep.coerceIn(1, 60)).apply()
        schedule(c)
    }

    /** Updates schedule frequency and retention count while automatic backup is already enabled. */
    fun updateSchedule(c: Context, everyDays: Int, keep: Int) {
        prefs(c).edit()
            .putInt("every", everyDays.coerceIn(1, 30))
            .putInt("keep", keep.coerceIn(1, 60))
            .apply()
        schedule(c)
    }

    fun disable(c: Context) {
        prefs(c).edit().remove("pw").putBoolean("enabled", false).apply()
        WorkManager.getInstance(c).cancelUniqueWork(WORK)
    }

    /** Cancels scheduled backups and wipes stored auto-backup credentials and Keystore keys on reset. */
    fun clearLocalState(c: Context) {
        runCatching { WorkManager.getInstance(c).cancelUniqueWork(WORK) }
        prefs(c).edit().clear().commit()
        protector.deleteKey()
    }

    fun schedule(c: Context) {
        val s = settings(c)
        if (!s.enabled) return
        val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(s.everyDays.toLong(), TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    /** One backup now. Returns the file name; failures are recorded for the settings screen. */
    suspend fun runNow(c: Context): String {
        val s = settings(c)
        try {
            val folder = requireNotNull(s.folderUri) { "No backup folder chosen" }
            val pw = prefs(c).getString("pw", null)?.let { protector.unseal(it) } ?: throw IllegalStateException("Turn automatic backup on again to set its password")
            val bytes = (c.applicationContext as DuitApplication).container.backupRestoreCoordinator.createEncryptedBackup(pw.toCharArray())
            val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val name = PREFIX + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + EXT
            val doc = DocumentsContract.createDocument(c.contentResolver, parent, "application/octet-stream", name)
                ?: throw IllegalStateException("The folder didn't accept a new file. Check the storage app is signed in and has space.")
            c.contentResolver.openOutputStream(doc, "w")!!.use { it.write(bytes) }
            prune(c, folder, s.keep)
            prefs(c).edit().putLong("lastOk", System.currentTimeMillis()).remove("lastError").apply()
            return name
        } catch (t: Throwable) {
            prefs(c).edit().putString("lastError", t.message ?: t.javaClass.simpleName).apply()
            throw t
        }
    }

    /** duit. automatic backups in the folder, newest first (other files are ignored and never touched). */
    fun list(c: Context): List<BackupFile> {
        val folder = settings(c).folderUri ?: return emptyList()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val out = mutableListOf<BackupFile>()
        c.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { cur ->
            while (cur.moveToNext()) {
                val name = cur.getString(1) ?: continue
                if (!name.startsWith(PREFIX) || !name.endsWith(EXT)) continue
                out += BackupFile(name, DocumentsContract.buildDocumentUriUsingTree(folder, cur.getString(0)), cur.getLong(2), cur.getLong(3))
            }
        }
        return out.sortedByDescending { it.name }
    }

    private fun prune(c: Context, folder: Uri, keep: Int) {
        list(c).drop(keep).forEach { runCatching { DocumentsContract.deleteDocument(c.contentResolver, it.documentUri) } }
    }

    fun read(c: Context, file: BackupFile): ByteArray =
        c.contentResolver.openInputStream(file.documentUri)!!.use { BackupCryptoEngine.readBoundedBackup(it, null) }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching { AutoBackup.runNow(applicationContext) }
        .fold({ Result.success() }, { if (runAttemptCount < 3) Result.retry() else Result.failure() })
}
