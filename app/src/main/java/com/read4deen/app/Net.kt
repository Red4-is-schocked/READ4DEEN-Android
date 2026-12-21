package com.read4deen.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpStatusException(val code: Int, val body: String) : IOException("HTTP $code")

/** Tiny HTTP helper on top of HttpURLConnection, so the app needs no networking library. */
object Net {
    suspend fun get(url: String, timeoutMs: Int = 20_000): String =
        withContext(Dispatchers.IO) { execute(url, "GET", null, emptyMap(), timeoutMs) }

    suspend fun postJson(url: String, json: String, headers: Map<String, String>, timeoutMs: Int = 60_000): String =
        withContext(Dispatchers.IO) {
            execute(url, "POST", json, headers + ("Content-Type" to "application/json"), timeoutMs)
        }

    private fun execute(url: String, method: String, body: String?, headers: Map<String, String>, timeoutMs: Int): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("Accept", "application/json")
            for ((k, v) in headers) conn.setRequestProperty(k, v)
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code in 200..299) {
                return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val err = try {
                conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            } catch (_: Exception) {
                ""
            }
            throw HttpStatusException(code, err)
        } finally {
            conn.disconnect()
        }
    }
}
