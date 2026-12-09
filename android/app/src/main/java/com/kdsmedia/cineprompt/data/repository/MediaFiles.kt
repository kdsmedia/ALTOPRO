package com.kdsmedia.cineprompt.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.kdsmedia.cineprompt.data.remote.GeneratedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaFiles(private val context: Context) {

    private val root = File(context.filesDir, "media").apply { mkdirs() }

    fun projectDir(projectId: String): File = File(root, projectId).apply { mkdirs() }

    fun imageFile(projectId: String, sceneNumber: Int): File {
        val png = File(projectDir(projectId), "scene_${sceneNumber.toString().padStart(3, '0')}.png")
        if (png.exists()) return png
        val jpg = File(projectDir(projectId), "scene_${sceneNumber.toString().padStart(3, '0')}.jpg")
        if (jpg.exists()) return jpg
        return png
    }

    fun thumbnailFile(projectId: String): File {
        val png = File(projectDir(projectId), "thumbnail.png")
        if (png.exists()) return png
        val jpg = File(projectDir(projectId), "thumbnail.jpg")
        if (jpg.exists()) return jpg
        return png
    }

    fun videoFile(projectId: String, sceneNumber: Int): File =
        File(projectDir(projectId), "scene_${sceneNumber.toString().padStart(3, '0')}.mp4")

    fun castPhotoFile(projectId: String, index: Int): File =
        File(projectDir(projectId), "cast_${index.toString().padStart(2, '0')}.jpg")

    fun hasImage(projectId: String, sceneNumber: Int): Boolean =
        imageFile(projectId, sceneNumber).exists()

    fun hasVideo(projectId: String, sceneNumber: Int): Boolean = videoFile(projectId, sceneNumber).exists()

    fun hasThumbnail(projectId: String): Boolean = thumbnailFile(projectId).exists()

    suspend fun writeImage(projectId: String, sceneNumber: Int, image: GeneratedImage): File {
        val extension = if (detectImageMime(image.bytes) == "image/jpeg") "jpg" else "png"
        val target = File(
            projectDir(projectId),
            "scene_${sceneNumber.toString().padStart(3, '0')}.$extension"
        )
        write(target, image.bytes)
        val other = File(
            projectDir(projectId),
            "scene_${sceneNumber.toString().padStart(3, '0')}.${if (extension == "png") "jpg" else "png"}"
        )
        if (other.exists()) other.delete()
        return target
    }

    suspend fun writeThumbnail(projectId: String, image: GeneratedImage): File {
        val extension = if (detectImageMime(image.bytes) == "image/jpeg") "jpg" else "png"
        val target = File(projectDir(projectId), "thumbnail.$extension")
        write(target, image.bytes)
        val other = File(projectDir(projectId), "thumbnail.${if (extension == "png") "jpg" else "png"}")
        if (other.exists()) other.delete()
        return target
    }

    private fun detectImageMime(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        return "image/png"
    }

    fun mimeTypeOf(file: File): String {
        val header = ByteArray(12)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (read >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (read >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (read >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        ) {
            return "image/webp"
        }
        return "image/png"
    }

    suspend fun write(file: File, bytes: ByteArray) = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeBytes(bytes)
        if (file.exists()) file.delete()
        if (!temp.renameTo(file)) {
            temp.copyTo(file, overwrite = true)
            temp.delete()
        }
    }

    suspend fun readBase64(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
    }

    suspend fun exportToDownloads(
        displayName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CinePrompt AI")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            val output = runCatching { resolver.openOutputStream(uri) }.getOrNull()
                ?: run {
                    resolver.delete(uri, null, null)
                    return@withContext null
                }
            runCatching {
                output.use { it.write(bytes) }
            }.onFailure {
                resolver.delete(uri, null, null)
                return@withContext null
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            @Suppress("DEPRECATION")
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val folder = File(downloads, "CinePrompt AI").apply { mkdirs() }
            var target = File(folder, displayName)
            if (target.exists()) {
                val base = displayName.substringBeforeLast('.')
                val ext = displayName.substringAfterLast('.', "")
                target = File(folder, "${base}_${System.currentTimeMillis()}.$ext")
            }
            runCatching {
                target.writeBytes(bytes)
                Uri.fromFile(target)
            }.getOrNull()
        }
    }

    suspend fun deleteProjectMedia(projectId: String) = withContext(Dispatchers.IO) {
        projectDir(projectId).deleteRecursively()
        Unit
    }
}
