package com.tertiaryinfotech.tiapei

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

class ApiException(message: String, val status: Int = 0) : Exception(message)

/** JSON client for the LMS mobile API (`/api/mobile/v1/`*). Errors are `{"error": "<message>"}`. */
class Api(private val store: TokenStore, private val onSessionExpired: () -> Unit) {

    suspend fun get(path: String, query: Map<String, String> = emptyMap()): JSONObject =
        withContext(Dispatchers.IO) { send(path, "GET", query, null) }

    suspend fun post(path: String, body: JSONObject = JSONObject()): JSONObject =
        withContext(Dispatchers.IO) { send(path, "POST", emptyMap(), body) }

    private fun send(path: String, method: String, query: Map<String, String>, body: JSONObject?): JSONObject {
        val url = (Site.apiUrl + path).toHttpUrl().newBuilder().apply {
            query.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build()
        val token = store.token
        val role = store.role
        val request = Request.Builder().url(url)
            .header("Accept", "application/json")
            .header("User-Agent", userAgent)
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .apply { if (role != null) header("X-TIA-Role", role) }
            .apply {
                if (method == "POST") post((body ?: JSONObject()).toString().toRequestBody(JSON)) else get()
            }
            .build()

        val (status, text) = try {
            client.newCall(request).execute().use { it.code to (it.body?.string() ?: "") }
        } catch (e: IOException) {
            if (BuildConfig.DEBUG) Log.w("TIALMS", "$method $path failed: ${e.message}")
            throw ApiException("Can't reach ${Site.academy}. Check your connection and try again.")
        }
        if (BuildConfig.DEBUG) Log.d("TIALMS", "$method $path -> $status")
        val json = try { JSONObject(text) } catch (e: Exception) { null }
        if (status !in 200..299) {
            if (status == 401 && token != null && !path.startsWith("auth/")) onSessionExpired()
            val msg = json?.optString("error").orEmpty()
            throw ApiException(msg.ifEmpty { "Something went wrong ($status). Please try again." }, status)
        }
        return json ?: throw ApiException("The server sent an unexpected reply. Please try again.", status)
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        val userAgent = "TIALMS-Android/${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"

        val client: OkHttpClient = OkHttpClient.Builder()
            .dns(Ipv4FirstDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .build()
    }
}

/** IPv4 first, so a network with broken IPv6 does not wait out a connect timeout on every call. */
private object Ipv4FirstDns : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        Dns.SYSTEM.lookup(hostname).sortedBy { if (it is Inet4Address) 0 else 1 }
}

/** The session token, the chosen view and the last profile, encrypted on this device only. */
class TokenStore(context: Context) {
    private val prefs: SharedPreferences = open(context.applicationContext)

    var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit { if (value == null) remove("token") else putString("token", value) }

    /** "student" or "teacher": sent as X-TIA-Role. */
    var role: String?
        get() = prefs.getString("role", null)
        set(value) = prefs.edit { if (value == null) remove("role") else putString("role", value) }

    var userJson: String?
        get() = prefs.getString("user", null)
        set(value) = prefs.edit { if (value == null) remove("user") else putString("user", value) }

    fun clear() = prefs.edit { clear() }

    private companion object {
        const val FILE = "session"

        fun open(context: Context): SharedPreferences {
            fun create(): SharedPreferences {
                val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
                return EncryptedSharedPreferences.create(
                    context, FILE, key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            }
            return try {
                create()
            } catch (e: Exception) {
                // Keystore key lost (e.g. restored from another device): start over signed out.
                context.deleteSharedPreferences(FILE)
                create()
            }
        }
    }
}
