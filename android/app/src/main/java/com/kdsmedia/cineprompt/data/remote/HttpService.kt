package com.kdsmedia.cineprompt.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(
    val status: Int,
    val rawBody: String,
    override val message: String
) : Exception(message)

class HttpService {

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.MINUTES)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun post(
        url: String,
        headers: Map<String, String>,
        body: String,
        maxRetries: Int = 4
    ): String = withContext(Dispatchers.IO) {
        execute(url, headers, body, maxRetries)
    }

    suspend fun get(
        url: String,
        headers: Map<String, String>,
        maxRetries: Int = 2
    ): String = withContext(Dispatchers.IO) {
        execute(url, headers, null, maxRetries)
    }

    suspend fun getBytes(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): ByteArray = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (key, value) -> builder.header(key, value) }
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (io: IOException) {
            throw IOException("Gagal mengunduh hasil dari server AI. Periksa koneksi internet.", io)
        }
        response.use { res ->
            if (!res.isSuccessful) {
                throw ApiException(res.code, res.body?.string().orEmpty(), "Gagal mengunduh hasil (${res.code}).")
            }
            res.body?.bytes() ?: throw IOException("Server AI mengembalikan file kosong.")
        }
    }

    private suspend fun execute(
        url: String,
        headers: Map<String, String>,
        body: String?,
        maxRetries: Int
    ): String {
        var attempt = 0
        var backoffMs = 1_500L

        while (true) {
            val builder = Request.Builder().url(url)
            headers.forEach { (key, value) -> builder.header(key, value) }
            if (body != null) {
                builder.post(body.toRequestBody(JSON_MEDIA))
            } else {
                builder.get()
            }

            val response = try {
                client.newCall(builder.build()).execute()
            } catch (io: IOException) {
                if (attempt >= maxRetries) {
                    throw IOException(
                        "Tidak bisa terhubung ke server AI. Periksa koneksi internet lalu coba lagi.",
                        io
                    )
                }
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(20_000L)
                attempt++
                continue
            }

            response.use { res ->
                val text = res.body?.string().orEmpty()
                if (res.isSuccessful) return text

                val retryable = res.code == 429 || res.code in 500..599
                if (retryable && attempt < maxRetries) {
                    val retryAfter = res.header("Retry-After")?.toLongOrNull()
                    val wait = if (retryAfter != null && retryAfter > 0) {
                        (retryAfter * 1_000L).coerceAtMost(30_000L)
                    } else {
                        backoffMs
                    }
                    delay(wait)
                    backoffMs = (backoffMs * 2).coerceAtMost(20_000L)
                    attempt++
                    return@use
                }

                throw ApiException(res.code, text, friendlyMessage(res.code, text))
            }
        }
    }

    private fun friendlyMessage(status: Int, raw: String): String {
        val detail = extractErrorMessage(raw)
        return when (status) {
            400 -> "Permintaan ditolak oleh server AI (400)." + detail
            401, 403 -> "API key ditolak ($status). Pastikan key benar dan punya akses ke model ini." + detail
            404 -> "Model atau endpoint tidak tersedia (404). Coba pilih model lain di Pengaturan." + detail
            429 -> "Kuota atau batas permintaan tercapai (429). Tunggu sebentar lalu coba lagi." + detail
            in 500..599 -> "Server AI sedang bermasalah ($status). Coba lagi beberapa saat lagi." + detail
            else -> "Permintaan AI gagal ($status)." + detail
        }
    }

    private fun extractErrorMessage(raw: String): String {
        if (raw.isBlank()) return ""
        val message = runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
        val trimmed = (message ?: raw).take(300)
        return if (trimmed.isBlank()) "" else " Detail: $trimmed"
    }

    private companion object {
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
