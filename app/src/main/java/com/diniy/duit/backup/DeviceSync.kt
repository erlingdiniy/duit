package com.diniy.duit.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.sqlite.db.SupportSQLiteDatabase
import com.diniy.duit.DuitApplication
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.security.AndroidKeyStoreSecretProtector
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Encrypted file-based sync between the user's own devices (Beta). One AES-256-GCM file in a folder the user picks
 * (a Google Drive folder via the system picker works), guarded by [SyncPlanner]: fast-forward when only one side
 * changed, an explicit choice when both did, refusal of older files, and a safety backup before any overwrite.
 * Not real-time and not multi-user collaboration: devices exchange the whole ledger, one writer at a time.
 */
object DeviceSync {
    private const val PREFS = "duit_device_sync"
    private const val PREFIX = "duit-sync"
    private const val EXT = ".duitsync"
    private const val FILE = PREFIX + EXT
    private const val SAFETY_PREFIX = "duit-sync-safety-"
    private const val SAFETY_KEEP = 3
    private val protector by lazy { AndroidKeyStoreSecretProtector("duit_device_sync_password_v1") }

    data class Settings(val folderUri: Uri?, val enabled: Boolean, val deviceName: String, val lastGeneration: Long, val lastSyncMs: Long, val lastError: String?)

    /**
     * Result of reading the folder. [remote] is decrypted and validated; nothing has been applied yet.
     * [canMerge]: both devices changed, and this device still holds the file it last synced (the merge base).
     */
    data class Check(val decision: SyncDecision, val remote: DecryptedBackupBundle?, val duplicateFiles: Int,
                     val remoteBytes: ByteArray? = null, val canMerge: Boolean = false)

    class ConcurrentWriteException : IllegalStateException("Another device synced a moment ago. Check again before writing.")

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun deviceId(c: Context): String = prefs(c).getString("deviceId", null)
        ?: UUID.randomUUID().toString().also { prefs(c).edit().putString("deviceId", it).apply() }

    fun settings(c: Context): Settings = prefs(c).let { p ->
        Settings(p.getString("folder", null)?.let(Uri::parse), p.getString("pw", null) != null,
            p.getString("name", null) ?: "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            p.getLong("gen", 0L), p.getLong("lastOk", 0L), p.getString("lastError", null))
    }

    private fun state(c: Context) = prefs(c).let { LocalSyncState(it.getLong("gen", 0L), it.getString("fp", null), it.getString("rfp", null)) }

    // The last synced file (still encrypted with the sync password): the common base for a record-level merge.
    private fun baseFile(c: Context) = java.io.File(c.noBackupFilesDir, "device_sync_base.duitsync")
    private fun saveBase(c: Context, bytes: ByteArray) {
        val tmp = java.io.File(c.noBackupFilesDir, "device_sync_base.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(baseFile(c))) { baseFile(c).delete(); tmp.renameTo(baseFile(c)) }
    }

    fun setFolder(c: Context, tree: Uri) {
        c.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        // A different folder is a different sync group: start as a first join so nothing is overwritten silently.
        prefs(c).edit().putString("folder", tree.toString()).putLong("gen", 0L).remove("fp").remove("rfp").apply()
        baseFile(c).delete()
    }

    /** Same password on every device. Kept on this device only, sealed with an Android Keystore key. */
    fun enable(c: Context, password: CharArray, deviceName: String) {
        require(password.size >= 12) { "Use at least 12 characters" }
        require(settings(c).folderUri != null) { "Choose a sync folder first" }
        prefs(c).edit().putString("pw", protector.seal(String(password))).putString("name", deviceName.trim().take(40).ifBlank { settings(c).deviceName }).apply()
    }

    fun disable(c: Context) {
        prefs(c).edit().remove("pw").putLong("gen", 0L).remove("fp").remove("rfp").apply()
        baseFile(c).delete()
    }

    /** Removes all local sync credentials, Keystore keys, and cached sync state during factory reset. */
    fun clearLocalState(c: Context) {
        prefs(c).edit().clear().commit()
        baseFile(c).delete()
        java.io.File(c.noBackupFilesDir, "device_sync_base.tmp").delete()
        protector.deleteKey()
    }

    private fun password(c: Context): CharArray = prefs(c).getString("pw", null)?.let { protector.unseal(it)?.toCharArray() }
        ?: throw IllegalStateException("Turn device sync on again to set its password")

    private fun container(c: Context) = (c.applicationContext as DuitApplication).container

    private data class RemoteFile(val name: String, val uri: Uri)

    private fun listFiles(c: Context, folder: Uri, match: (String) -> Boolean): List<RemoteFile> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val out = mutableListOf<RemoteFile>()
        c.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cur ->
            while (cur.moveToNext()) {
                val name = cur.getString(1) ?: continue
                if (match(name)) out += RemoteFile(name, DocumentsContract.buildDocumentUriUsingTree(folder, cur.getString(0)))
            }
        }
        return out
    }

    // Cloud apps rename clashing uploads ("duit-sync (1).duitsync"), so every copy is read, never just the first.
    private fun syncFiles(c: Context, folder: Uri) = listFiles(c, folder) { it.startsWith(PREFIX) && it.endsWith(EXT) && !it.startsWith(SAFETY_PREFIX) }

    private class Remote(val first: RemoteFile, val second: SyncMeta, val third: DecryptedBackupBundle, val bytes: ByteArray)

    private suspend fun readRemote(c: Context, folder: Uri, pw: CharArray): List<Remote> =
        syncFiles(c, folder).map { f ->
            val bytes = c.contentResolver.openInputStream(f.uri)!!.use { BackupCryptoEngine.readBoundedBackup(it, null) }
            val (meta, bundle) = container(c).backupRestoreCoordinator.openSyncFile(bytes, pw)
            Remote(f, meta, bundle, bytes)
        }

    /** The stored base, if it is the file this device last synced. */
    private suspend fun openBase(c: Context, pw: CharArray): DecryptedBackupBundle? {
        val f = baseFile(c).takeIf { it.exists() } ?: return null
        val (meta, bundle) = runCatching { container(c).backupRestoreCoordinator.openSyncFile(f.readBytes(), pw) }.getOrNull() ?: return null
        return bundle.takeIf { meta.generation == state(c).lastGeneration }
    }

    /** Reads and decrypts the folder, and decides. Applies nothing. */
    suspend fun check(c: Context): Check = recordErrors(c) {
        val folder = requireNotNull(settings(c).folderUri) { "No sync folder chosen" }
        val pw = password(c)
        try {
            val remotes = readRemote(c, folder, pw)
            val newest = remotes.maxByOrNull { it.second.generation }
            val local = container(c).backupRestoreCoordinator.currentLedgerFingerprint()
            var decision = SyncPlanner.decide(local, state(c), newest?.second)
            // Two copies at the top generation with different data = two devices wrote at once.
            val rivals = remotes.filter { it.second.generation == newest?.second?.generation }.map { it.second.fingerprint }.toSet()
            if (newest != null && rivals.size > 1 && decision !is SyncDecision.Rollback) decision = SyncDecision.Conflict(newest.second, firstJoin = false)
            prefs(c).edit().remove("lastError").apply()
            val canMerge = decision is SyncDecision.Conflict && !decision.firstJoin &&
                newest?.third?.ledger?.syncRecords?.isNotEmpty() == true && openBase(c, pw)?.ledger?.syncRecords?.isNotEmpty() == true
            Check(decision, newest?.third, remotes.size - 1, newest?.bytes, canMerge)
        } finally {
            pw.fill('\u0000')
        }
    }

    /** Writes this device's data as the new sync file. Re-checks the folder first so a concurrent write is never lost. */
    suspend fun push(c: Context, nextGeneration: Long, expectedRemoteGeneration: Long?): Unit = recordErrors(c) {
        val folder = requireNotNull(settings(c).folderUri) { "No sync folder chosen" }
        val pw = password(c)
        try {
            val current = readRemote(c, folder, pw)
            if (current.maxOfOrNull { it.second.generation } != expectedRemoteGeneration) throw ConcurrentWriteException()
            val coordinator = container(c).backupRestoreCoordinator
            val fp = coordinator.currentLedgerFingerprint()
            val meta = SyncMeta(nextGeneration, deviceId(c), settings(c).deviceName, System.currentTimeMillis(), fp)
            val bytes = coordinator.createSyncFile(pw, meta)
            val primary = current.firstOrNull { it.first.name == FILE }?.first?.uri ?: createDoc(c, folder, FILE)
            c.contentResolver.openOutputStream(primary, "wt")!!.use { it.write(bytes) }
            current.filter { it.first.uri != primary }.forEach { runCatching { DocumentsContract.deleteDocument(c.contentResolver, it.first.uri) } }
            markSynced(c, nextGeneration, fp, fp)
            saveBase(c, bytes)
        } finally {
            pw.fill('\u0000')
        }
    }

    /** Replaces this device's data with [remote], after writing an encrypted safety backup of the current data. */
    suspend fun pull(c: Context, meta: SyncMeta, remote: DecryptedBackupBundle, remoteBytes: ByteArray): String = recordErrors(c) {
        val folder = requireNotNull(settings(c).folderUri) { "No sync folder chosen" }
        val pw = password(c)
        try {
            val coordinator = container(c).backupRestoreCoordinator
            val safetyName = SAFETY_PREFIX + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".duitbackup"
            val safety = coordinator.createEncryptedBackup(pw)
            c.contentResolver.openOutputStream(createDoc(c, folder, safetyName), "w")!!.use { it.write(safety) }
            listFiles(c, folder) { it.startsWith(SAFETY_PREFIX) }.sortedByDescending { it.name }.drop(SAFETY_KEEP)
                .forEach { runCatching { DocumentsContract.deleteDocument(c.contentResolver, it.uri) } }
            coordinator.restoreBackupAtomically(remote)
            markSynced(c, meta.generation, coordinator.currentLedgerFingerprint(), meta.fingerprint)
            saveBase(c, remoteBytes)
            safetyName
        } finally {
            pw.fill('\u0000')
        }
    }

    /** The folder already holds exactly this device's data: record it as synced. */
    fun adopt(c: Context, meta: SyncMeta, remoteBytes: ByteArray?) {
        markSynced(c, meta.generation, meta.fingerprint, meta.fingerprint)
        remoteBytes?.let { saveBase(c, it) }
    }

    /** Opens the remote file and the base as throwaway in-memory databases (no triggers: ids come from the files). */
    private suspend fun <T> withMergeInputs(c: Context, remote: DecryptedBackupBundle, block: suspend (SupportSQLiteDatabase, SupportSQLiteDatabase) -> T): T {
        val pw = password(c)
        val base = try { openBase(c, pw) } finally { pw.fill('\u0000') } ?: throw IllegalStateException("This device no longer has the last synced copy, so it can't merge. Choose which data to keep instead.")
        val r = Room.inMemoryDatabaseBuilder(c, DuitDatabase::class.java).build()
        val b = Room.inMemoryDatabaseBuilder(c, DuitDatabase::class.java).build()
        try {
            r.backupDao().replaceAllLedgerDataAtomically(remote.ledger)
            b.backupDao().replaceAllLedgerDataAtomically(base.ledger)
            return block(r.openHelper.writableDatabase, b.openHelper.writableDatabase)
        } finally { r.close(); b.close() }
    }

    /** Dry run for the preview: what a merge would change on this device. Changes nothing. */
    suspend fun previewMerge(c: Context, remote: DecryptedBackupBundle): RecordMerge.Plan = recordErrors(c) {
        withContext(Dispatchers.IO) { withMergeInputs(c, remote) { r, b -> RecordMerge.plan(DuitDatabase.getInstance(c).openHelper.writableDatabase, r, b) } }
    }

    /**
     * Merges [remote] into this device (after a safety backup), then sends the merged ledger to the folder.
     * Once the local merge commits, this device counts as synced with [meta] (base = that file) before sending, so a
     * failed send never makes a later merge add the same running-total change twice.
     */
    suspend fun merge(c: Context, meta: SyncMeta, remote: DecryptedBackupBundle, remoteBytes: ByteArray): RecordMerge.Result = recordErrors(c) {
        val folder = requireNotNull(settings(c).folderUri) { "No sync folder chosen" }
        val pw = password(c)
        val coordinator = container(c).backupRestoreCoordinator
        val result = try {
            val safetyName = SAFETY_PREFIX + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".duitbackup"
            c.contentResolver.openOutputStream(createDoc(c, folder, safetyName), "w")!!.use { it.write(coordinator.createEncryptedBackup(pw)) }
            val db = DuitDatabase.getInstance(c)
            withContext(Dispatchers.IO) {
                withMergeInputs(c, remote) { r, b ->
                    // Plan again inside the transaction: the preview may be stale by now.
                    db.runInTransaction<RecordMerge.Result> {
                        val w = db.openHelper.writableDatabase
                        RecordMerge.apply(w, RecordMerge.plan(w, r, b))
                    }
                }
            }
        } finally {
            pw.fill('\u0000')
        }
        markSynced(c, meta.generation, meta.fingerprint, meta.fingerprint)
        saveBase(c, remoteBytes)
        push(c, meta.generation + 1, meta.generation)
        result
    }

    private fun markSynced(c: Context, gen: Long, fp: String, remoteFp: String) {
        prefs(c).edit().putLong("gen", gen).putString("fp", fp).putString("rfp", remoteFp)
            .putLong("lastOk", System.currentTimeMillis()).remove("lastError").apply()
    }

    private fun createDoc(c: Context, folder: Uri, name: String): Uri {
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        return DocumentsContract.createDocument(c.contentResolver, parent, "application/octet-stream", name)
            ?: throw IllegalStateException("The folder didn't accept a new file. Check the storage app is signed in and has space.")
    }

    private inline fun <T> recordErrors(c: Context, block: () -> T): T = try {
        block()
    } catch (t: Throwable) {
        val msg = when (t) {
            is BackupAuthOrIntegrityException -> "Wrong sync password, or the sync file was changed outside duit."
            else -> t.message ?: t.javaClass.simpleName
        }
        prefs(c).edit().putString("lastError", msg).apply()
        throw if (t is BackupAuthOrIntegrityException) IllegalStateException(msg, t) else t
    }
}
