package com.diniy.duit.backup

/**
 * Metadata sealed inside the encrypted sync file (AES-GCM authenticates it with the data).
 * [generation] grows by one on every write; [fingerprint] is the ledger hash the file holds.
 */
data class SyncMeta(
    val generation: Long,
    val writerDeviceId: String,
    val writerDeviceName: String,
    val writtenAtEpochMs: Long,
    val fingerprint: String
)

/**
 * What this device remembers from its last successful sync. generation 0 = never synced.
 * [lastFingerprint] = this device's ledger right after that sync; [lastRemoteFingerprint] = the file's fingerprint then.
 */
data class LocalSyncState(val lastGeneration: Long, val lastFingerprint: String?, val lastRemoteFingerprint: String? = lastFingerprint)

sealed interface SyncDecision {
    /** Nothing to do. [adopt] = the file already matches this device, so just record it as synced. */
    data class UpToDate(val adopt: SyncMeta?) : SyncDecision
    /** Only this device changed (or there is no file yet): write [nextGeneration] if the folder still holds [expectedRemote]. */
    data class Push(val nextGeneration: Long, val expectedRemote: Long?) : SyncDecision
    /** Only the other device changed: replace this device's data with the file (after a safety backup). */
    data class Pull(val remote: SyncMeta) : SyncDecision
    /** Both sides changed since the last common sync, or this device never synced. The user must choose. */
    data class Conflict(val remote: SyncMeta, val firstJoin: Boolean) : SyncDecision
    /** The file is older than what this device already synced: possible rollback or stale copy. Never applied. */
    data class Rollback(val remote: SyncMeta, val lastGeneration: Long) : SyncDecision
}

/**
 * File-based sync between the user's own devices: one encrypted snapshot, optimistic concurrency by generation.
 * This is a handoff model, not record-level merge: the ledger uses per-device auto-increment ids, so two devices'
 * new records can't be merged safely. Concurrent edits surface as a [SyncDecision.Conflict] for the user.
 */
object SyncPlanner {
    fun decide(localFingerprint: String, state: LocalSyncState, remote: SyncMeta?): SyncDecision {
        if (remote == null) return SyncDecision.Push(state.lastGeneration + 1, expectedRemote = null)
        if (remote.generation < state.lastGeneration) return SyncDecision.Rollback(remote, state.lastGeneration)
        if (remote.fingerprint == localFingerprint) {
            return SyncDecision.UpToDate(adopt = remote.takeIf { it.generation != state.lastGeneration || state.lastFingerprint != localFingerprint })
        }
        if (state.lastGeneration == 0L) return SyncDecision.Conflict(remote, firstJoin = true)
        // Same generation but different content: another device raced this one. Never pick a side silently.
        if (remote.generation == state.lastGeneration && remote.fingerprint != state.lastRemoteFingerprint) {
            return SyncDecision.Conflict(remote, firstJoin = false)
        }
        val localChanged = localFingerprint != state.lastFingerprint
        val remoteChanged = remote.generation != state.lastGeneration
        return when {
            !localChanged && !remoteChanged -> SyncDecision.UpToDate(null)
            localChanged && !remoteChanged -> SyncDecision.Push(remote.generation + 1, remote.generation)
            !localChanged -> SyncDecision.Pull(remote)
            else -> SyncDecision.Conflict(remote, firstJoin = false)
        }
    }
}

/** Plaintext layout inside the encrypted sync file. */
internal object SyncEnvelope {
    private const val FORMAT = 1

    fun wrap(meta: SyncMeta, payloadJson: String): String = org.json.JSONObject().apply {
        put("duitSync", FORMAT)
        put("meta", org.json.JSONObject().apply {
            put("generation", meta.generation)
            put("writerDeviceId", meta.writerDeviceId)
            put("writerDeviceName", meta.writerDeviceName)
            put("writtenAtEpochMs", meta.writtenAtEpochMs)
            put("fingerprint", meta.fingerprint)
        })
        put("payload", payloadJson)
    }.toString()

    fun unwrap(plaintext: String): Pair<SyncMeta, String> {
        val root = try { org.json.JSONObject(plaintext) } catch (e: org.json.JSONException) {
            throw BackupFormatException("This isn't a duit. sync file.", e)
        }
        if (root.optInt("duitSync", 0) != FORMAT) throw BackupFormatException("This isn't a duit. sync file, or it's from a newer app version.")
        val m = root.getJSONObject("meta")
        val meta = SyncMeta(
            generation = m.getLong("generation"),
            writerDeviceId = m.getString("writerDeviceId"),
            writerDeviceName = m.optString("writerDeviceName", "Another device"),
            writtenAtEpochMs = m.getLong("writtenAtEpochMs"),
            fingerprint = m.getString("fingerprint")
        )
        if (meta.generation < 1) throw BackupFormatException("Sync file is damaged.")
        return meta to root.getString("payload")
    }
}
