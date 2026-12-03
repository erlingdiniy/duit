package com.diniy.duit.feature.community

import android.content.Context
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PublicRequest(val id: String, val title: String, val description: String, val status: String, val plannedVersion: String, val votes: Int)
data class PublicRoadmapItem(val id: String, val title: String, val description: String, val stage: String, val plannedVersion: String, val targetDate: String)

sealed interface SubmitResult {
    data object Sent : SubmitResult
    data object Duplicate : SubmitResult
    data object RateLimited : SubmitResult
    data class Rejected(val code: String) : SubmitResult
}

/**
 * Public feature requests and roadmap on the duit. Worker. Sends no financial data and no account:
 * only the text the user types and a random per-install id (hashed by the server) to stop double votes.
 */
class PublicCommunityClient(private val baseUrl: String, private val context: Context) {
    private val prefs = context.getSharedPreferences("duit_community", Context.MODE_PRIVATE)

    private val installId: String
        get() = prefs.getString(KEY_INSTALL, null) ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_INSTALL, it).apply() }

    fun votedIds(): Set<String> = prefs.getStringSet(KEY_VOTED, emptySet()).orEmpty()

    suspend fun requests(): List<PublicRequest> = parseRequests(get("/v1/public/requests"))

    suspend fun roadmap(): List<PublicRoadmapItem> = parseRoadmap(get("/v1/public/roadmap"))

    suspend fun submit(title: String, description: String): SubmitResult {
        val (code, body) = post("/v1/public/requests", JSONObject().put("title", title).put("description", description).put("installId", installId).put("website", ""))
        return when {
            code == 429 -> SubmitResult.RateLimited
            code !in 200..299 -> SubmitResult.Rejected(body.optString("error", "HTTP_$code"))
            body.optBoolean("duplicate") -> SubmitResult.Duplicate
            else -> SubmitResult.Sent
        }
    }

    /** Returns the new vote count, or null when the server refused. */
    suspend fun vote(id: String, remove: Boolean): Int? {
        val (code, body) = post("/v1/public/requests/${java.net.URLEncoder.encode(id, "UTF-8")}/vote", JSONObject().put("installId", installId).put("remove", remove))
        if (code !in 200..299) return null
        val voted = votedIds().toMutableSet().apply { if (remove) remove(id) else add(id) }
        prefs.edit().putStringSet(KEY_VOTED, voted).apply()
        return body.optInt("votes")
    }

    private suspend fun get(path: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = open(path, "GET")
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun post(path: String, body: JSONObject): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
        val conn = open(path, "POST")
        try {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            code to runCatching { JSONObject(text) }.getOrDefault(JSONObject())
        } finally {
            conn.disconnect()
        }
    }

    private fun open(path: String, method: String): HttpURLConnection =
        (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }

    companion object {
        private const val KEY_INSTALL = "community_install_id"
        private const val KEY_VOTED = "community_voted"

        fun parseRequests(json: JSONObject): List<PublicRequest> {
            val arr = json.optJSONArray("items") ?: JSONArray()
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublicRequest(o.optString("id"), o.optString("title"), o.optString("description"), o.optString("status"), o.optString("plannedVersion"), o.optInt("votes"))
            }
        }

        fun parseRoadmap(json: JSONObject): List<PublicRoadmapItem> {
            val arr = json.optJSONArray("items") ?: JSONArray()
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublicRoadmapItem(o.optString("id"), o.optString("title"), o.optString("description"), o.optString("stage"), o.optString("plannedVersion"), o.optString("targetDate"))
            }
        }
    }
}
