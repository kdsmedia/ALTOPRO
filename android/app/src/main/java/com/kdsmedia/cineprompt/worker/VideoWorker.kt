package com.kdsmedia.cineprompt.worker

import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.kdsmedia.cineprompt.data.local.ProjectStore
import com.kdsmedia.cineprompt.data.local.SettingsStore
import com.kdsmedia.cineprompt.data.repository.GenerationRepository
import com.kdsmedia.cineprompt.data.repository.MediaFiles

class VideoWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val projectId = inputData.getString(KEY_PROJECT_ID) ?: return failure("ID proyek kosong.")
        val sceneNumber = inputData.getInt(KEY_SCENE_NUMBER, -1)
        if (sceneNumber < 0) return failure("Nomor scene tidak valid.")

        val projectStore = ProjectStore(applicationContext)
        val project = projectStore.load(projectId) ?: return failure("Proyek tidak ditemukan.")
        val scene = project.scenes.firstOrNull { it.sceneNumber == sceneNumber }
            ?: return failure("Scene tidak ditemukan.")

        var lastPercent = -10

        return try {
            setForeground(foregroundInfo(project.title, sceneNumber, 0))
            val repository = GenerationRepository(
                context = applicationContext,
                settingsStore = SettingsStore(applicationContext),
                projectStore = projectStore,
                mediaFiles = MediaFiles(applicationContext)
            )
            val file = coroutineScope {
                val progressChannel = Channel<Int>(Channel.UNLIMITED)
                val updater = launch {
                    for (percent in progressChannel) {
                        setProgress(workDataOf(KEY_PROGRESS to percent))
                        if (percent - lastPercent >= 10 || percent >= 100) {
                            lastPercent = percent
                            runCatching {
                                applicationContext.getSystemService(NotificationManager::class.java)
                                    ?.notify(
                                        VideoNotifications.notificationId(sceneNumber),
                                        VideoNotifications.build(
                                            applicationContext,
                                            project.title,
                                            sceneNumber,
                                            percent
                                        )
                                    )
                            }
                        }
                    }
                }
                try {
                    repository.generateSceneVideo(project, scene) { percent ->
                        progressChannel.trySend(percent)
                    }
                } finally {
                    progressChannel.close()
                    updater.join()
                }
            }
            Result.success(workDataOf(KEY_PATH to file.absolutePath))
        } catch (error: Exception) {
            failure(error.message ?: "Gagal membuat video.")
        }
    }

    private fun foregroundInfo(title: String, sceneNumber: Int, progress: Int): ForegroundInfo {
        val notification = VideoNotifications.build(applicationContext, title, sceneNumber, progress)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                VideoNotifications.notificationId(sceneNumber),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(VideoNotifications.notificationId(sceneNumber), notification)
        }
    }

    private fun failure(message: String): Result =
        Result.failure(workDataOf(KEY_ERROR to message))

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_SCENE_NUMBER = "scene_number"
        const val KEY_PROGRESS = "progress"
        const val KEY_PATH = "path"
        const val KEY_ERROR = "error"

        fun uniqueName(projectId: String, sceneNumber: Int) = "video_${projectId}_$sceneNumber"
    }
}
