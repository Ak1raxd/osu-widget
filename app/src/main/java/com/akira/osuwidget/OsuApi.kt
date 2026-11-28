package com.akira.osuwidget

import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class OsuException(message: String, val retryable: Boolean = true) : Exception(message)

object OsuApi {
    private const val TOKEN_URL = "https://osu.ppy.sh/oauth/token"
    private const val API_BASE = "https://osu.ppy.sh/api/v2"
    private const val USER_AGENT = "osu-widget/1.0 (+https://github.com/)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var tokenExpiresAt: Long = 0L

    val usesEmbeddedCredentials: Boolean
        get() = BuildConfig.OSU_CLIENT_ID.isNotBlank() && BuildConfig.OSU_CLIENT_SECRET.isNotBlank()

    fun fetchStats(apiBase: String, username: String, mode: String): Stats {
        return if (usesEmbeddedCredentials) {
            fetchDirect(username, mode)
        } else {
            fetchViaWorker(apiBase, username, mode)
        }
    }

    private fun fetchViaWorker(apiBase: String, username: String, mode: String): Stats {
        val base = apiBase.trim().trimEnd('/')
        val url = try {
            "$base/stats".toHttpUrl().newBuilder()
                .addQueryParameter("user", username)
                .addQueryParameter("mode", mode)
                .build()
        } catch (e: Exception) {
            throw OsuException("Invalid API address", false)
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw httpError(resp.code, body)
            return Stats.fromJson(body, username, mode)
        }
    }

    private fun fetchDirect(username: String, mode: String): Stats {
        var token = getToken()
        var resp = callUser(token, username, mode)
        if (resp.code == 401) {
            resp.close()
            cachedToken = null
            tokenExpiresAt = 0L
            token = getToken()
            resp = callUser(token, username, mode)
        }

        resp.use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw httpError(response.code, body)
            val json = JSONObject(body)
            val bestPp = fetchBestPp(token, json.optLong("id", -1L), mode)
            return Stats.fromOsuProfile(json, mode, bestPp)
        }
    }

    private fun fetchBestPp(token: String, userId: Long, mode: String): Double? {
        if (userId <= 0) return null
        return try {
            val url = "$API_BASE/users/$userId/scores/best".toHttpUrl().newBuilder()
                .addQueryParameter("mode", mode)
                .addQueryParameter("limit", "1")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                val scores = org.json.JSONArray(body)
                if (scores.length() == 0) return null
                val first = scores.optJSONObject(0) ?: return null
                if (first.isNull("pp")) null else first.optDouble("pp").takeIf { !it.isNaN() }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun callUser(token: String, username: String, mode: String): Response {
        val encoded = URLEncoder.encode(username, "UTF-8").replace("+", "%20")
        val segment = if (username.all { it.isDigit() }) username else "@$encoded"
        val url = "$API_BASE/users/$segment/$mode".toHttpUrl()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        return client.newCall(request).execute()
    }

    private fun getToken(): String {
        val now = System.currentTimeMillis()
        val current = cachedToken
        if (current != null && now < tokenExpiresAt) return current

        val form = FormBody.Builder()
            .add("client_id", BuildConfig.OSU_CLIENT_ID)
            .add("client_secret", BuildConfig.OSU_CLIENT_SECRET)
            .add("grant_type", "client_credentials")
            .add("scope", "public")
            .build()
        val request = Request.Builder()
            .url(TOKEN_URL)
            .header("User-Agent", USER_AGENT)
            .post(form)
            .build()

        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw httpError(resp.code, text, "OAuth")
            val json = JSONObject(text)
            val token = json.optString("access_token")
            if (token.isBlank()) throw OsuException("Failed to get token", false)
            val expiresIn = json.optLong("expires_in", 3600L)
            cachedToken = token
            tokenExpiresAt = now + (expiresIn - 300).coerceAtLeast(60L) * 1000L
            return token
        }
    }

    private fun httpError(code: Int, body: String, prefix: String = "HTTP"): OsuException {
        val detail = runCatching {
            val json = JSONObject(body)
            json.optString("error_description").ifBlank { json.optString("error") }
        }.getOrNull().orEmpty()
        val message = if (detail.isBlank()) "$prefix $code" else "$prefix $code: $detail"
        return OsuException(message, code >= 500)
    }
}
