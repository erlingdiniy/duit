package com.diniy.duit.sharedspace

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.diniy.duit.security.AndroidKeyStoreSecretProtector
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared Finance on this device. Each space lives in its own file under app storage, apart from the personal ledger
 * (nothing here touches wallets, transactions or backups). Private key and space keys are sealed with an Android
 * Keystore key; the shared folder only ever holds encrypted logs and admin-signed wrapped keys.
 */
object SpaceStore {
    private val protector by lazy { AndroidKeyStoreSecretProtector("duit_shared_space_v1") }
    private const val MAX_FILE_BYTES = 2L * 1024 * 1024
    /** Join requests made just before an invite expired still reach the admin for this long after. */
    private const val REQUEST_GRACE_MS = 7L * 24 * 60 * 60 * 1000
    /** Spaces from before v2 handed out the space key inside invites; the admin rotates it once. */
    private const val FORMAT = 2

    class Space internal constructor(internal val json: JSONObject) {
        val id: String get() = json.getString("id")
        val name: String get() = json.getString("name")
        val me: String get() = json.getString("me")
        val myName: String get() = json.getString("myName")
        val adminId: String get() = json.getString("adminId")
        val isAdmin: Boolean get() = me == adminId
        val folder: Uri get() = Uri.parse(json.getString("folder"))
        val adminPublicKey: ByteArray get() = SpaceCrypto.dec(json.getString("adminPub"))
        val myPublicKey: ByteArray get() = SpaceCrypto.dec(json.getString("myPub"))
        internal val events: MutableList<SignedEvent>
            get() = json.getJSONArray("events").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { e -> SignedEvent(e.getString("b"), e.getString("s")) } }.toMutableList() }
    }

    private class Secrets(val privateKey: ByteArray, val keyring: MutableMap<Int, ByteArray>)

    private fun loadSeen(s: Space): List<SpaceFiles.Log> =
        s.json.optString("seen").takeIf { it.isNotEmpty() }?.let { protector.unseal(it) }?.let { runCatching { LogHistory.decode(it) }.getOrNull() }.orEmpty()

    private fun saveSeen(s: Space, logs: List<SpaceFiles.Log>) { s.json.put("seen", protector.seal(LogHistory.encode(logs))) }

    private fun keyEntries(s: Space): List<SignedEvent> = (s.json.optJSONArray("keyEntries") ?: JSONArray()).let { a ->
        (0 until a.length()).map { a.getJSONObject(it).let { e -> SignedEvent(e.getString("b"), e.getString("s")) } }
    }

    private fun dir(c: Context) = File(c.filesDir, "spaces").apply { mkdirs() }
    private fun file(c: Context, id: String) = File(dir(c), "$id.json")

    fun list(c: Context): List<Space> = dir(c).listFiles { f -> f.name.endsWith(".json") }.orEmpty()
        .mapNotNull { runCatching { Space(JSONObject(it.readText())) }.getOrNull() }.sortedBy { it.name }

    fun get(c: Context, id: String): Space = Space(JSONObject(file(c, id).readText()))

    private fun save(c: Context, s: Space) {
        val tmp = File(dir(c), "${s.id}.tmp"); tmp.writeText(s.json.toString())
        if (!tmp.renameTo(file(c, s.id))) { file(c, s.id).delete(); tmp.renameTo(file(c, s.id)) }
    }

    private fun secrets(s: Space): Secrets {
        val o = JSONObject(protector.unseal(s.json.getString("sealed")) ?: error("This phone's key for the space is unavailable."))
        val ring = o.getJSONObject("keys").let { k -> k.keys().asSequence().associate { it.toInt() to SpaceCrypto.dec(k.getString(it)) }.toMutableMap() }
        return Secrets(SpaceCrypto.dec(o.getString("priv")), ring)
    }

    private fun seal(s: Space, sec: Secrets) {
        val keys = JSONObject().apply { sec.keyring.forEach { (e, k) -> put(e.toString(), SpaceCrypto.enc(k)) } }
        s.json.put("sealed", protector.seal(JSONObject().put("priv", SpaceCrypto.enc(sec.privateKey)).put("keys", keys).toString()))
    }

    private fun appendEvent(s: Space, sec: Secrets, type: String, fields: JSONObject.() -> Unit) {
        val events = s.events
        events += SignedEvent.create(SpaceCrypto.privateKey(sec.privateKey), events.size + 1, type, System.currentTimeMillis(), fields)
        s.json.put("events", JSONArray().apply { events.forEach { put(it.toJson()) } })
    }

    // ---------- folder I/O (Storage Access Framework) ----------

    private fun children(c: Context, folder: Uri): List<Pair<String, Uri>> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val out = mutableListOf<Pair<String, Uri>>()
        c.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cur ->
            while (cur.moveToNext()) cur.getString(1)?.let { out += it to DocumentsContract.buildDocumentUriUsingTree(folder, cur.getString(0)) }
        }
        return out
    }

    private fun write(c: Context, folder: Uri, name: String, text: String) {
        val existing = children(c, folder).firstOrNull { it.first == name }?.second
        val target = existing ?: DocumentsContract.createDocument(c.contentResolver,
            DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder)), "application/octet-stream", name)
            ?: throw IllegalStateException("The folder didn't accept a new file. Check the storage app is signed in and has space.")
        c.contentResolver.openOutputStream(target, "wt")!!.use { it.write(text.toByteArray()) }
    }

    private fun read(c: Context, uri: Uri): String? = c.contentResolver.openInputStream(uri)?.use { i ->
        runCatching { String(com.diniy.duit.backup.BackupCryptoEngine.readBoundedBackup(i, null, MAX_FILE_BYTES), Charsets.UTF_8) }.getOrNull()
    }

    private fun currentEpoch(sec: Secrets) = sec.keyring.keys.maxOrNull() ?: -1

    private fun publishMine(c: Context, s: Space, sec: Secrets) {
        val e = currentEpoch(sec)
        if (e < 0) return // not approved yet: nothing to encrypt with
        write(c, s.folder, SpaceFiles.logName(s.id, s.me), SpaceFiles.encodeLog(s.id, s.me, e, sec.keyring.getValue(e), s.myPublicKey, s.events))
    }

    private fun publishKeys(c: Context, s: Space) = write(c, s.folder, SpaceFiles.keysName(s.id), SpaceFiles.encodeKeys(s.id, keyEntries(s)))

    private fun remove(c: Context, uri: Uri) { runCatching { DocumentsContract.deleteDocument(c.contentResolver, uri) } }

    private fun takeFolder(c: Context, tree: Uri) =
        c.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

    // ---------- actions ----------

    @Synchronized
    fun create(c: Context, spaceName: String, myName: String, folder: Uri): Space {
        takeFolder(c, folder)
        val identity = SpaceCrypto.newIdentity()
        val me = SpaceCrypto.newId()
        val s = Space(JSONObject().put("id", SpaceCrypto.newId()).put("name", spaceName.trim().take(40)).put("me", me).put("myName", myName.trim().take(40))
            .put("adminId", me).put("adminPub", SpaceCrypto.enc(identity.public.encoded)).put("myPub", SpaceCrypto.enc(identity.public.encoded))
            .put("folder", folder.toString()).put("events", JSONArray()).put("keyEntries", JSONArray()).put("v", FORMAT))
        val sec = Secrets(identity.private.encoded, mutableMapOf(0 to SpaceCrypto.newSpaceKey()))
        appendEvent(s, sec, "join") { put("name", s.myName); put("pub", SpaceCrypto.enc(s.myPublicKey)) }
        seal(s, sec); save(c, s)
        publishMine(c, s, sec); publishKeys(c, s)
        return s
    }

    /** A new invite (valid 24 hours), also placed in the shared folder so the short code can find it. Holds no key. */
    @Synchronized
    fun invite(c: Context, space: Space): SignedInvite {
        val s = get(c, space.id) // fresh copy: the caller's may predate a refresh
        check(s.isAdmin) { "Only the admin can invite." }
        val sec = secrets(s)
        val inv = Invite(s.id, s.name, s.adminId, s.adminPublicKey, System.currentTimeMillis() + Invite.VALID_MS, SpaceCrypto.newId())
        val signed = SignedInvite.create(inv, SpaceCrypto.privateKey(sec.privateKey))
        write(c, s.folder, "duit-space-${s.id}-invite-${inv.nonce}.json", signed.fileText())
        s.json.put("invites", (s.json.optJSONArray("invites") ?: JSONArray()).put(JSONObject().put("nonce", inv.nonce).put("x", inv.expiresAtMs)))
        save(c, s)
        return signed
    }

    /** Joiner: finds the invite for a typed short code in the folder they picked. */
    fun lookupInvite(c: Context, folder: Uri, code: String): SignedInvite {
        val texts = children(c, folder).filter { it.first.startsWith("duit-space-") && it.first.contains("-invite-") && it.first.endsWith(".json") }
            .mapNotNull { read(c, it.second) }
        return SignedInvite.fromFolder(code, texts, System.currentTimeMillis())
    }

    /**
     * Joiner: sends a join request only the admin can read. Space keys arrive after the admin approves in person,
     * so until then this phone can't read the space at all.
     */
    @Synchronized
    fun join(c: Context, signed: SignedInvite, myName: String, folder: Uri): Space {
        val invite = signed.invite
        require(list(c).none { it.id == invite.spaceId }) { "This phone is already in that space." }
        takeFolder(c, folder)
        val identity = SpaceCrypto.newIdentity()
        val s = Space(JSONObject().put("id", invite.spaceId).put("name", invite.spaceName).put("me", SpaceCrypto.newId()).put("myName", myName.trim().take(40))
            .put("adminId", invite.adminId).put("adminPub", SpaceCrypto.enc(invite.adminPublicKey)).put("myPub", SpaceCrypto.enc(identity.public.encoded))
            .put("folder", folder.toString()).put("events", JSONArray()).put("inviteX", invite.expiresAtMs))
        val sec = Secrets(identity.private.encoded, mutableMapOf())
        appendEvent(s, sec, "join") { put("name", s.myName); put("pub", SpaceCrypto.enc(s.myPublicKey)) }
        seal(s, sec); save(c, s)
        write(c, folder, "duit-space-${s.id}-${s.me}.join",
            JoinRequests.encode(s.id, SpaceCrypto.publicKey(invite.adminPublicKey), s.me, s.myName, identity, invite.nonce))
        return s
    }

    /**
     * Reads every member's file, picks up new keys, and moves this phone's own file to the newest key. Also repairs
     * what an interrupted sync left behind (own file or keys file missing entries) and, for the admin, clears expired
     * invites and handled join requests from the folder.
     */
    @Synchronized
    fun refresh(c: Context, id: String): SpaceState {
        val s = get(c, id); val sec = secrets(s)
        val now = System.currentTimeMillis()
        val files = children(c, s.folder).filter { SpaceFiles.isSpaceFile(s.id, it.first) }
        val adminPub = SpaceCrypto.publicKey(s.adminPublicKey)
        // Every copy of the keys file counts (a storage app may keep duplicates); entries are admin-signed anyway.
        val folderKeys = files.filter { it.first == SpaceFiles.keysName(s.id) }
            .flatMap { (_, uri) -> read(c, uri)?.let { runCatching { SpaceFiles.decodeKeyEntries(s.id, it) }.getOrNull() }.orEmpty() }.distinct()
        runCatching { SpaceFiles.unwrapMyKeys(s.id, folderKeys, adminPub, s.me, SpaceCrypto.privateKey(sec.privateKey)) }.getOrNull()?.forEach { (e, k) -> sec.keyring[e] = k }
        var locked = 0
        val readLogs = files.filter { it.first.endsWith(".log") }.mapNotNull { (_, uri) ->
            runCatching { read(c, uri)?.let { SpaceFiles.decodeLog(s.id, it, sec.keyring) ?: run { locked++; null } } }.getOrNull()
        }
        if (sec.keyring.isEmpty()) {
            seal(s, sec); save(c, s)
            val expired = s.json.optLong("inviteX", Long.MAX_VALUE).let { it != Long.MAX_VALUE && now > it + REQUEST_GRACE_MS }
            return SpaceState(emptyList(), emptyList(), emptyList(), emptyMap(), emptyList(),
                if (expired) listOf("The invite expired before the admin approved you. Leave this space, ask for a new invite and join again.") else emptyList(),
                awaitingApproval = true)
        }
        val history = LogHistory.merge(loadSeen(s), readLogs.filter { it.memberId != s.me })
        saveSeen(s, history.kept)

        // Admin: join requests addressed to this admin, for invites this phone issued and that haven't long expired.
        val invites = s.json.optJSONArray("invites")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty()
        val issued = invites.filter { now <= it.getLong("x") + REQUEST_GRACE_MS }.map { it.getString("nonce") }.toSet()
        val joinFiles = if (!s.isAdmin) emptyList() else files.filter { it.first.endsWith(".join") }.map { (_, uri) ->
            uri to read(c, uri)?.let { JoinRequests.decode(s.id, it, SpaceCrypto.privateKey(sec.privateKey)) }
        }
        val requests = joinFiles.mapNotNull { it.second }.filter { it.nonce in issued }
        val writtenEpoch = s.json.optInt("writtenEpoch", -1)
        // This phone's own entries are authoritative here, even before the folder shows the file just written.
        val withMine = history.logs + SpaceFiles.Log(s.me, s.myPublicKey, s.events)
        val mine = s.events.map { it.json }
        val approvedByMe = if (s.isAdmin) mine.filter { it.optString("t") == "approve" }.map { it.getString("member") }.toSet() else emptySet()
        val revokedByMe = if (s.isAdmin) mine.filter { it.optString("t") == "revoke" }.map { it.getString("member") }.toSet() else emptySet()
        val st = SpaceReducer.reduce(s.id, s.adminId, s.adminPublicKey, withMine).let { st ->
            var w = (st.warnings + history.warnings).distinct()
            if (locked > 0) w = w.filterNot { it.startsWith("The admin's file") } +
                "$locked member file(s) use a newer space key that this phone wasn't given. If the admin removed you, you can't read or add anything new."
            if (readLogs.none { it.memberId == s.me } && writtenEpoch == currentEpoch(sec)) w = w + "Your own file isn't in the folder yet. Check the folder is shared and synced."
            val known = st.members.map { it.id }.toSet()
            // Approved members whose phone hasn't synced yet show as approved; the rest wait for the safety-code check.
            val pending = requests.filter { it.memberId !in known }.distinctBy { it.memberId }.map {
                SpaceMember(it.memberId, it.name, it.publicKey, when (it.memberId) {
                    in revokedByMe -> MemberStatus.REVOKED
                    in approvedByMe -> MemberStatus.APPROVED_SYNCING
                    else -> MemberStatus.PENDING
                }, false)
            }
            st.copy(members = st.members + pending, warnings = w, lockedFiles = locked)
        }

        var keysChanged = s.isAdmin && !folderKeys.containsAll(keyEntries(s))
        val checkpointed = s.isAdmin && addCheckpoints(s, sec, st, history.kept)
        var warnings = st.warnings
        if (s.isAdmin && s.json.optInt("v", 1) < FORMAT) {
            rotateKey(s, sec, st.members.filter { it.status == MemberStatus.APPROVED || it.status == MemberStatus.APPROVED_SYNCING })
            s.json.put("v", FORMAT); keysChanged = true
            warnings = warnings + "The space key was changed once to retire keys that older invite codes carried."
        }
        seal(s, sec); save(c, s)
        val myCopies = readLogs.filter { it.memberId == s.me && it.publicKey.contentEquals(s.myPublicKey) }
        // Present but older, cut short or unreadable (an interrupted write): write it again.
        val myFileStale = files.any { it.first == SpaceFiles.logName(s.id, s.me) } && myCopies.none { it.events == s.events }
        if (writtenEpoch != currentEpoch(sec) || myFileStale || checkpointed) {
            publishMine(c, s, sec); s.json.put("writtenEpoch", currentEpoch(sec)); save(c, s)
            warnings = warnings.filterNot { it.startsWith("Your own file isn't") }
        }
        if (keysChanged) publishKeys(c, s)

        if (s.isAdmin) {
            val live = invites.filter { now <= it.getLong("x") }.map { it.getString("nonce") }.toSet()
            files.filter { it.first.startsWith("duit-space-${s.id}-invite-") && it.first.removeSuffix(".json").substringAfterLast("-invite-") !in live }
                .forEach { remove(c, it.second) }
            val settled = st.members.filter { it.status == MemberStatus.APPROVED || it.status == MemberStatus.REVOKED }.map { it.id }.toSet()
            joinFiles.filter { (_, r) -> r != null && (r.memberId in settled || r.nonce !in issued) }.forEach { remove(c, it.first) }
            s.json.put("invites", JSONArray().apply { invites.filter { it.getString("nonce") in issued }.forEach { put(it) } }); save(c, s)
        }
        return st.copy(warnings = warnings)
    }

    fun addExpense(c: Context, id: String, title: String, amountSen: Long, split: List<String>, epochDay: Long) = act(c, id) { s, sec ->
        require(amountSen in 1..SpaceReducer.MAX_SEN && split.isNotEmpty())
        appendEvent(s, sec, "expense") { put("id", SpaceCrypto.newId()); put("title", title.trim().take(60)); put("amount", amountSen); put("split", JSONArray(split)); put("day", epochDay) }
    }

    fun settle(c: Context, id: String, to: String, amountSen: Long, epochDay: Long) = act(c, id) { s, sec ->
        require(amountSen in 1..SpaceReducer.MAX_SEN)
        appendEvent(s, sec, "settle") { put("id", SpaceCrypto.newId()); put("to", to); put("amount", amountSen); put("day", epochDay) }
    }

    fun delete(c: Context, id: String, entryKey: String) = act(c, id) { s, sec ->
        require(entryKey.startsWith(s.me + ":")) { "You can only delete your own entries." }
        appendEvent(s, sec, "delete") { put("target", entryKey.substringAfter(':')) }
    }

    /** Admin: approve [member] after both phones showed the same safety code; hands it every space key so far. */
    fun approve(c: Context, id: String, member: SpaceMember) = act(c, id) { s, sec ->
        check(s.isAdmin)
        appendEvent(s, sec, "approve") { put("member", member.id); put("pub", SpaceCrypto.enc(SpaceCrypto.sha256(member.publicKey))) }
        val pub = SpaceCrypto.publicKey(member.publicKey)
        addKeyEntry(s, SpaceFiles.keyEntry(s.id, SpaceCrypto.privateKey(sec.privateKey), sec.keyring.map { (e, k) -> Triple(member.id, pub, e to k) }, System.currentTimeMillis()))
    }

    /**
     * Admin: revoke [member]. Their entries up to now stay (history is shared); anything they add later is ignored.
     * A new space key goes to everyone else, so they can't read what is written from now on.
     */
    fun revoke(c: Context, id: String, member: SpaceMember, memberSeqSeen: Int, others: List<SpaceMember>) = act(c, id) { s, sec ->
        check(s.isAdmin && member.id != s.adminId)
        // Cut-off at what this phone has seen, with a signed hash of it so nobody can rewrite those entries later.
        val kept = loadSeen(s).firstOrNull { it.memberId == member.id && it.publicKey.contentEquals(member.publicKey) }
        val lastSeq = maxOf(memberSeqSeen, kept?.events?.size ?: 0)
        appendEvent(s, sec, "revoke") {
            put("member", member.id); put("lastSeq", lastSeq)
            if (kept != null && kept.events.size >= lastSeq) put("h", SpaceFiles.historyHash(kept.events, lastSeq))
        }
        rotateKey(s, sec, others.filter { (it.status == MemberStatus.APPROVED || it.status == MemberStatus.APPROVED_SYNCING) && it.id != member.id })
    }

    /**
     * Admin: signs a history checkpoint for each member whose file grew since the last one (approved members up to
     * their latest entry, removed members up to their cut-off). Returns true when the admin's own log changed.
     */
    private fun addCheckpoints(s: Space, sec: Secrets, st: SpaceState, kept: List<SpaceFiles.Log>): Boolean {
        val mine = s.events.map { it.json }
        val done = HashMap<String, Int>()
        mine.forEach { j ->
            when (j.optString("t")) {
                "checkpoint" -> done.merge(j.getString("member"), j.getInt("upTo"), ::maxOf)
                "revoke" -> if (j.has("h")) done.merge(j.getString("member"), j.getInt("lastSeq"), ::maxOf)
            }
        }
        val cutOff = mine.filter { it.optString("t") == "revoke" }.associate { it.getString("member") to it.getInt("lastSeq") }
        var changed = false
        st.members.filter { !it.isAdmin && (it.status == MemberStatus.APPROVED || it.status == MemberStatus.REVOKED) }.forEach { m ->
            val log = kept.firstOrNull { it.memberId == m.id && it.publicKey.contentEquals(m.publicKey) } ?: return@forEach
            val seq = minOf(log.events.size, cutOff[m.id] ?: Int.MAX_VALUE)
            if (seq > (done[m.id] ?: 0)) {
                appendEvent(s, sec, "checkpoint") { put("member", m.id); put("upTo", seq); put("h", SpaceFiles.historyHash(log.events, seq)) }
                changed = true
            }
        }
        return changed
    }

    /** New space key for [recipients] only (the admin keeps it too); everyone re-seals their file with it on refresh. */
    private fun rotateKey(s: Space, sec: Secrets, recipients: List<SpaceMember>) {
        val next = currentEpoch(sec) + 1
        val key = SpaceCrypto.newSpaceKey()
        sec.keyring[next] = key
        val to = recipients.filter { it.id != s.me }.map { it.id to it.publicKey } + (s.me to s.myPublicKey)
        addKeyEntry(s, SpaceFiles.keyEntry(s.id, SpaceCrypto.privateKey(sec.privateKey), to.map { (m, p) -> Triple(m, SpaceCrypto.publicKey(p), next to key) }, System.currentTimeMillis()))
    }

    /** How many events [member]'s file had when last read: the revocation cut-off. */
    @Synchronized
    fun seenSeq(c: Context, id: String, memberId: String): Int {
        val s = get(c, id); val sec = secrets(s)
        val inFolder = children(c, s.folder).filter { it.first == SpaceFiles.logName(s.id, memberId) }
            .maxOfOrNull { (_, uri) -> runCatching { read(c, uri)?.let { SpaceFiles.decodeLog(s.id, it, sec.keyring) }?.events?.size }.getOrNull() ?: 0 } ?: 0
        return maxOf(inFolder, loadSeen(s).filter { it.memberId == memberId }.maxOfOrNull { it.events.size } ?: 0)
    }

    /** Removes the space from this phone only. Files in the shared folder are left for the others. */
    @Synchronized
    fun leave(c: Context, id: String) { file(c, id).delete() }

    /** Removes all local Shared Finance metadata and its Keystore wrapper key on factory reset. */
    @Synchronized
    fun clearLocalState(c: Context) {
        dir(c).deleteRecursively()
        protector.deleteKey()
    }

    private fun addKeyEntry(s: Space, e: SignedEvent) {
        s.json.put("keyEntries", (s.json.optJSONArray("keyEntries") ?: JSONArray()).put(e.toJson()))
    }

    /** Saves locally first, then writes the folder: an interrupted write is repaired by the next refresh. */
    @Synchronized
    private fun act(c: Context, id: String, block: (Space, Secrets) -> Unit) {
        val s = get(c, id); val sec = secrets(s)
        block(s, sec)
        seal(s, sec); save(c, s)
        publishMine(c, s, sec); s.json.put("writtenEpoch", currentEpoch(sec)); save(c, s)
        if (s.isAdmin) publishKeys(c, s)
    }
}
