package com.kdsmedia.cineprompt.data.remote

data class ReferenceImage(
    val mimeType: String,
    val base64: String
)

data class GeneratedImage(
    val mimeType: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is GeneratedImage && mimeType == other.mimeType && bytes.contentEquals(other.bytes))

    override fun hashCode(): Int = 31 * mimeType.hashCode() + bytes.contentHashCode()
}

data class GeneratedVideo(
    val mimeType: String,
    val bytes: ByteArray
)

object JsonText {
    fun clean(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```")) {
            text = text.removePrefix("```json").removePrefix("```").trim()
            if (text.endsWith("```")) text = text.dropLast(3).trim()
        }
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) {
            text = text.substring(start, end + 1)
        }
        return text
    }
}
