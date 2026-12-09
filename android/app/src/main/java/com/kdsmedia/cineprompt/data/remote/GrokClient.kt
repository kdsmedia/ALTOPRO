package com.kdsmedia.cineprompt.data.remote

import android.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class GrokClient(private val http: HttpService) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generateJson(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val body = buildJsonObject {
            put("model", model)
            put("temperature", 0.3)
            putJsonObject("response_format") { put("type", "json_object") }
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                }
                addJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                }
            }
        }

        val response = http.post(
            url = "$BASE/chat/completions",
            headers = auth(apiKey),
            body = body.toString()
        )
        val root = json.parseToJsonElement(response).jsonObject
        val content = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject
            ?.get("content")?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Grok tidak mengembalikan teks.")
        return JsonText.clean(content)
    }

    suspend fun generateImage(apiKey: String, prompt: String): GeneratedImage {
        val body = buildJsonObject {
            put("model", IMAGE_MODEL)
            put("prompt", prompt.take(4_000))
            put("n", 1)
            put("response_format", "b64_json")
        }
        val response = http.post(
            url = "$BASE/images/generations",
            headers = auth(apiKey),
            body = body.toString()
        )
        val root = json.parseToJsonElement(response).jsonObject
        val item = root["data"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: throw IllegalStateException("Grok tidak mengembalikan gambar.")
        val b64 = item["b64_json"]?.jsonPrimitive?.contentOrNull
        if (!b64.isNullOrBlank()) {
            return GeneratedImage("image/png", Base64.decode(b64, Base64.DEFAULT))
        }
        val url = item["url"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Grok tidak mengembalikan URL gambar.")
        return GeneratedImage("image/png", http.getBytes(url))
    }

    suspend fun testConnection(apiKey: String): String {
        val response = http.get(
            url = "$BASE/models",
            headers = auth(apiKey)
        )
        val root = json.parseToJsonElement(response).jsonObject
        val count = root["data"]?.jsonArray?.size ?: 0
        return "Terhubung ke Grok. $count model tersedia."
    }

    private fun auth(apiKey: String) = mapOf(
        "Authorization" to "Bearer $apiKey",
        "Content-Type" to "application/json"
    )

    companion object {
        const val BASE = "https://api.x.ai/v1"
        const val IMAGE_MODEL = "grok-imagine-image"
    }
}
