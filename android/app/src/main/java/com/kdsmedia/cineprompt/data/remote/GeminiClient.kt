package com.kdsmedia.cineprompt.data.remote

import android.util.Base64
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class GeminiClient(private val http: HttpService) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generateJson(
        apiKey: String,
        prompt: String,
        schemaJson: String,
        models: List<String> = TEXT_MODELS,
        maxOutputTokens: Int = 24_576
    ): String {
        var lastError: Exception? = null
        for (model in models) {
            try {
                return generateJsonWithModel(apiKey, model, prompt, schemaJson, maxOutputTokens)
            } catch (error: ApiException) {
                lastError = error
                if (error.status == 404 || error.status == 400) continue
                throw error
            }
        }
        throw lastError ?: IllegalStateException("Tidak ada model teks Gemini yang tersedia.")
    }

    private suspend fun generateJsonWithModel(
        apiKey: String,
        model: String,
        prompt: String,
        schemaJson: String,
        maxOutputTokens: Int
    ): String {
        val body = buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        addJsonObject { put("text", prompt) }
                    }
                }
            }
            putJsonObject("generationConfig") {
                put("responseMimeType", "application/json")
                put("responseSchema", json.parseToJsonElement(schemaJson))
                put("maxOutputTokens", maxOutputTokens)
                put("temperature", 0.25)
            }
        }

        val response = http.post(
            url = "$BASE/models/$model:generateContent",
            headers = mapOf("x-goog-api-key" to apiKey),
            body = body.toString()
        )

        val root = json.parseToJsonElement(response).jsonObject
        val blockReason = root["promptFeedback"]?.jsonObject
            ?.get("blockReason")?.jsonPrimitive?.contentOrNull
        if (blockReason != null) {
            throw IllegalStateException("Permintaan diblokir oleh filter keamanan AI ($blockReason).")
        }

        val parts = root["candidates"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
            ?: emptyList()

        val text = parts.joinToString("") { part ->
            val obj = part.jsonObject
            val isThought = obj["thought"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() == true
            if (isThought) "" else obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        }.trim()

        if (text.isBlank()) {
            val finishReason = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("finishReason")?.jsonPrimitive?.contentOrNull
            throw IllegalStateException(
                "Respon teks Gemini kosong" + (finishReason?.let { " (finishReason: $it)" } ?: "") + "."
            )
        }
        return JsonText.clean(text)
    }

    suspend fun generateImage(
        apiKey: String,
        prompt: String,
        references: List<ReferenceImage>,
        aspectRatio: String
    ): GeneratedImage {
        var lastError: Exception? = null
        for (model in IMAGE_MODELS) {
            try {
                return generateImageWithModel(model, apiKey, prompt, references, aspectRatio)
            } catch (error: ApiException) {
                lastError = error
                if (error.status == 401 || error.status == 403 || error.status == 429) throw error
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw lastError ?: IllegalStateException("Tidak ada model gambar Gemini yang tersedia.")
    }

    private suspend fun generateImageWithModel(
        model: String,
        apiKey: String,
        prompt: String,
        references: List<ReferenceImage>,
        aspectRatio: String
    ): GeneratedImage {
        val body = buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        addJsonObject {
                            put("text", "$prompt\nAspect ratio: $aspectRatio.")
                        }
                        references.forEach { ref ->
                            addJsonObject {
                                putJsonObject("inlineData") {
                                    put("mimeType", ref.mimeType)
                                    put("data", ref.base64)
                                }
                            }
                        }
                    }
                }
            }
            putJsonObject("generationConfig") {
                putJsonArray("responseModalities") {
                    add(JsonPrimitive("TEXT"))
                    add(JsonPrimitive("IMAGE"))
                }
                putJsonObject("imageConfig") {
                    put("aspectRatio", aspectRatio)
                    put("imageSize", "1K")
                }
            }
        }

        val response = http.post(
            url = "$BASE/models/$model:generateContent",
            headers = mapOf("x-goog-api-key" to apiKey),
            body = body.toString()
        )
        val root = json.parseToJsonElement(response).jsonObject
        val parts = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
            ?: emptyList()

        parts.forEach { part ->
            val inline = part.jsonObject["inlineData"]?.jsonObject
                ?: part.jsonObject["inline_data"]?.jsonObject
            val data = inline?.get("data")?.jsonPrimitive?.contentOrNull
            if (!data.isNullOrBlank()) {
                val mime = inline["mimeType"]?.jsonPrimitive?.contentOrNull
                    ?: inline["mime_type"]?.jsonPrimitive?.contentOrNull
                    ?: "image/png"
                return GeneratedImage(mime, Base64.decode(data, Base64.DEFAULT))
            }
        }
        throw IllegalStateException("Model gambar Gemini tidak mengembalikan data gambar.")
    }

    suspend fun generateVideo(
        apiKey: String,
        model: String,
        prompt: String,
        reference: ReferenceImage?,
        aspectRatio: String
    ): GeneratedVideo {
        val body = buildJsonObject {
            put("model", model)
            putJsonArray("input") {
                reference?.let { ref ->
                    addJsonObject {
                        put("type", "image")
                        put("data", ref.base64)
                        put("mime_type", ref.mimeType)
                    }
                }
                addJsonObject {
                    put("type", "text")
                    put("text", prompt)
                }
            }
            putJsonObject("response_format") {
                put("type", "video")
                put("aspect_ratio", aspectRatio)
                put("resolution", "720p")
                put("duration", "10s")
            }
            putJsonObject("generation_config") {
                putJsonObject("video_config") {
                    put("task", if (reference != null) "image_to_video" else "text_to_video")
                }
            }
        }

        val response = http.post(
            url = "$BASE/interactions",
            headers = mapOf("x-goog-api-key" to apiKey),
            body = body.toString(),
            maxRetries = 1
        )
        val root = json.parseToJsonElement(response).jsonObject

        val direct = root["output_video"]?.jsonObject ?: root["outputVideo"]?.jsonObject
        val directData = direct?.get("data")?.jsonPrimitive?.contentOrNull
        if (!directData.isNullOrBlank()) {
            val mime = direct?.get("mime_type")?.jsonPrimitive?.contentOrNull
                ?: direct?.get("mimeType")?.jsonPrimitive?.contentOrNull
                ?: "video/mp4"
            return GeneratedVideo(mime, Base64.decode(directData, Base64.DEFAULT))
        }
        direct?.get("uri")?.jsonPrimitive?.contentOrNull?.let { uri ->
            return downloadVideo(apiKey, uri)
        }

        root["steps"]?.jsonArray?.forEach { step ->
            val content = step.jsonObject["content"]?.jsonArray ?: return@forEach
            content.forEach { item ->
                val obj = item.jsonObject
                if (obj["type"]?.jsonPrimitive?.contentOrNull == "video") {
                    val data = obj["data"]?.jsonPrimitive?.contentOrNull
                    if (!data.isNullOrBlank()) {
                        val mime = obj["mime_type"]?.jsonPrimitive?.contentOrNull ?: "video/mp4"
                        return GeneratedVideo(mime, Base64.decode(data, Base64.DEFAULT))
                    }
                    val uri = obj["uri"]?.jsonPrimitive?.contentOrNull
                    if (!uri.isNullOrBlank()) {
                        return downloadVideo(apiKey, uri)
                    }
                }
            }
        }

        val error = root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
        throw IllegalStateException(error ?: "Model video tidak mengembalikan data video.")
    }

    private suspend fun downloadVideo(apiKey: String, uri: String): GeneratedVideo {
        val base = if (uri.startsWith("http")) uri else "$BASE/${uri.trimStart('/')}"
        val url = if (base.contains(":download")) base else "$base:download?alt=media"
        var lastError: Exception? = null
        repeat(15) {
            try {
                val bytes = http.getBytes(url, mapOf("x-goog-api-key" to apiKey))
                return GeneratedVideo("video/mp4", bytes)
            } catch (error: Exception) {
                lastError = error
                delay(2_000)
            }
        }
        throw IllegalStateException(
            "Video sudah dibuat tetapi gagal diunduh dari server Gemini.",
            lastError
        )
    }

    suspend fun testConnection(apiKey: String): String {
        val response = http.get(
            url = "$BASE/models",
            headers = mapOf("x-goog-api-key" to apiKey)
        )
        val root = json.parseToJsonElement(response).jsonObject
        val count = root["models"]?.jsonArray?.size ?: 0
        return "Terhubung ke Gemini. $count model tersedia."
    }

    companion object {
        const val BASE = "https://generativelanguage.googleapis.com/v1beta"
        val IMAGE_MODELS = listOf("gemini-3.1-flash-image", "gemini-3-pro-image")
        val TEXT_MODELS = listOf("gemini-3-flash-preview", "gemini-2.5-flash")
    }
}
