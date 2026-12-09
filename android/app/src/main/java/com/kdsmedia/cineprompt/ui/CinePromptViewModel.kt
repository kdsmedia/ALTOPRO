package com.kdsmedia.cineprompt.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.kdsmedia.cineprompt.data.local.ProjectStore
import com.kdsmedia.cineprompt.data.local.SettingsStore
import com.kdsmedia.cineprompt.data.model.AiProvider
import com.kdsmedia.cineprompt.data.model.AppSettings
import com.kdsmedia.cineprompt.data.model.CastPhoto
import com.kdsmedia.cineprompt.data.model.CastPhotoRef
import com.kdsmedia.cineprompt.data.model.GenerationProgress
import com.kdsmedia.cineprompt.data.model.MediaState
import com.kdsmedia.cineprompt.data.model.MissingApiKeyException
import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.ProjectSummary
import com.kdsmedia.cineprompt.data.model.Scene
import com.kdsmedia.cineprompt.data.model.StudioForm
import com.kdsmedia.cineprompt.data.repository.GenerationRepository
import com.kdsmedia.cineprompt.data.repository.MediaFiles
import com.kdsmedia.cineprompt.domain.ScriptFormatter
import com.kdsmedia.cineprompt.worker.VideoWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

enum class Screen { STUDIO, RESULT, PROJECTS, SETTINGS }

data class GenerationUi(
    val running: Boolean = false,
    val stage: String = "",
    val percent: Int = 0
)

data class UiState(
    val screen: Screen = Screen.STUDIO,
    val form: StudioForm = StudioForm(),
    val settings: AppSettings = AppSettings(),
    val projects: List<ProjectSummary> = emptyList(),
    val project: Project? = null,
    val generation: GenerationUi = GenerationUi(),
    val images: Map<Int, MediaState> = emptyMap(),
    val videos: Map<Int, MediaState> = emptyMap(),
    val videoProgress: Map<Int, Int> = emptyMap(),
    val thumbnail: MediaState = MediaState.Idle,
    val castPhotos: List<CastPhoto> = emptyList(),
    val online: Boolean = true,
    val error: String? = null,
    val message: String? = null,
    val settingsBusy: Boolean = false,
    val testResult: String? = null
)

class CinePromptViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val projectStore = ProjectStore(application)
    private val mediaFiles = MediaFiles(application)
    private val repository = GenerationRepository(
        context = application,
        settingsStore = settingsStore,
        projectStore = projectStore,
        mediaFiles = mediaFiles
    )
    private val workManager = WorkManager.getInstance(application)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var generationJob: Job? = null
    private var episodeJob: Job? = null
    private var formSaveJob: Job? = null
    private val observedVideos = mutableSetOf<String>()
    private val connectivityManager =
        application.getSystemService(ConnectivityManager::class.java)
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: android.net.Network) {
            _state.update { it.copy(online = true) }
        }

        override fun onLost(network: android.net.Network) {
            _state.update { it.copy(online = isOnline()) }
        }

        override fun onCapabilitiesChanged(
            network: android.net.Network,
            networkCapabilities: NetworkCapabilities
        ) {
            _state.update {
                it.copy(online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
    }

    init {
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }
        _state.update { it.copy(online = isOnline()) }
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                _state.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            val saved = settingsStore.form.first()
            _state.update { current ->
                if (current.form.story.isBlank()) current.copy(form = saved) else current
            }
        }
        refreshProjects()
    }

    fun updateForm(transform: (StudioForm) -> StudioForm) {
        val updated = transform(_state.value.form)
        _state.update { it.copy(form = updated) }
        formSaveJob?.cancel()
        formSaveJob = viewModelScope.launch {
            delay(400)
            settingsStore.saveForm(updated)
        }
    }

    fun selectStyle(name: String) {
        updateForm { it.copy(characterStyle = name, visualStyle = "") }
    }

    fun addCastPhoto(uri: Uri) {
        if (_state.value.castPhotos.size >= 6) {
            _state.update { it.copy(error = "Maksimal 6 foto pemeran.") }
            return
        }
        viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) {
                runCatching { decodePhoto(uri) }.getOrNull()
            }
            if (photo == null) {
                _state.update { it.copy(error = "Foto tidak bisa dibaca. Pilih gambar lain.") }
            } else {
                _state.update { current ->
                    val name = photo.name.ifBlank { "Pemeran ${current.castPhotos.size + 1}" }
                    current.copy(castPhotos = current.castPhotos + photo.copy(name = name))
                }
            }
        }
    }

    fun renameCastPhoto(index: Int, name: String) {
        _state.update { current ->
            if (index !in current.castPhotos.indices) return@update current
            val list = current.castPhotos.toMutableList()
            list[index] = list[index].copy(name = name)
            current.copy(castPhotos = list)
        }
    }

    fun removeCastPhoto(index: Int) {
        _state.update { current ->
            if (index !in current.castPhotos.indices) return@update current
            current.copy(castPhotos = current.castPhotos.filterIndexed { i, _ -> i != index })
        }
    }

    fun generate() {
        val current = _state.value
        if (current.generation.running) return
        if (!isOnline()) {
            _state.update {
                it.copy(error = "Aplikasi ini wajib online. Sambungkan internet lalu coba lagi.")
            }
            return
        }
        if (current.form.story.trim().length < 10) {
            _state.update { it.copy(error = "Tulis ide cerita minimal satu kalimat.") }
            return
        }
        if (!current.settings.canGenerateText) {
            _state.update {
                it.copy(
                    error = "API key belum diisi. Buka Pengaturan dan masukkan API key Gemini atau Grok."
                )
            }
            return
        }

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            settingsStore.saveForm(current.form)
            _state.update {
                it.copy(
                    generation = GenerationUi(true, "Menyiapkan produksi...", 2),
                    error = null,
                    message = null
                )
            }
            try {
                val project = repository.generateProject(
                    form = current.form,
                    castPhotos = current.castPhotos,
                    onProgress = { progress: GenerationProgress ->
                        _state.update {
                            it.copy(
                                generation = GenerationUi(true, progress.stage, progress.percent)
                            )
                        }
                    }
                )
                _state.update {
                    it.copy(
                        generation = GenerationUi(),
                        project = project,
                        screen = Screen.RESULT,
                        images = emptyMap(),
                        videos = emptyMap(),
                        videoProgress = emptyMap(),
                        thumbnail = MediaState.Idle,
                        message = "Naskah selesai: ${project.scenes.size} scene, " +
                            "${project.blueprint.episodesCount} episode."
                    )
                }
                refreshProjects()
                refreshMedia()
            } catch (cancel: CancellationException) {
                _state.update {
                    it.copy(generation = GenerationUi(), message = "Generasi dibatalkan.")
                }
                throw cancel
            } catch (error: MissingApiKeyException) {
                _state.update {
                    it.copy(generation = GenerationUi(), error = error.message)
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        generation = GenerationUi(),
                        error = error.message ?: "Generasi gagal karena kesalahan tidak dikenal."
                    )
                }
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _state.update {
            it.copy(generation = GenerationUi(), message = "Generasi dibatalkan.")
        }
    }

    fun refreshProjects() {
        viewModelScope.launch {
            val list = projectStore.list()
            _state.update { it.copy(projects = list) }
        }
    }

    fun loadProject(id: String) {
        viewModelScope.launch {
            val project = projectStore.load(id)
            if (project == null) {
                _state.update { it.copy(error = "Proyek tidak ditemukan.") }
                return@launch
            }
            val photos = withContext(Dispatchers.IO) {
                project.castPhotos.mapNotNull { ref ->
                    val file = File(ref.path)
                    if (!file.exists()) return@mapNotNull null
                    val base64 = runCatching {
                        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                    }.getOrNull() ?: return@mapNotNull null
                    CastPhoto(
                        name = ref.name,
                        mimeType = ref.mimeType,
                        base64 = base64,
                        previewUri = Uri.fromFile(file).toString()
                    )
                }
            }
            _state.update {
                it.copy(
                    project = project,
                    castPhotos = photos,
                    screen = Screen.RESULT,
                    images = emptyMap(),
                    videos = emptyMap(),
                    videoProgress = emptyMap(),
                    thumbnail = MediaState.Idle,
                    error = null
                )
            }
            refreshMedia()
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            projectStore.delete(id)
            mediaFiles.deleteProjectMedia(id)
            _state.update { current ->
                current.copy(
                    projects = current.projects.filterNot { it.id == id },
                    project = current.project?.takeIf { it.id != id },
                    screen = if (current.project?.id == id) Screen.PROJECTS else current.screen,
                    message = "Proyek dihapus."
                )
            }
        }
    }

    fun saveProjectEdits() {
        val project = _state.value.project ?: return
        val photos = _state.value.castPhotos
        viewModelScope.launch {
            val refs = withContext(Dispatchers.IO) {
                photos.mapIndexedNotNull { index, photo ->
                    val bytes = runCatching {
                        Base64.decode(photo.base64, Base64.DEFAULT)
                    }.getOrNull() ?: return@mapIndexedNotNull null
                    val file = mediaFiles.castPhotoFile(project.id, index + 1)
                    mediaFiles.write(file, bytes)
                    CastPhotoRef(
                        name = photo.name,
                        path = file.absolutePath,
                        mimeType = photo.mimeType
                    )
                }
            }
            val updated = project.copy(
                castPhotos = refs,
                updatedAt = System.currentTimeMillis()
            )
            projectStore.save(updated)
            _state.update { it.copy(project = updated, message = "Proyek disimpan.") }
            refreshProjects()
        }
    }

    fun refreshMedia() {
        val project = _state.value.project ?: return
        viewModelScope.launch {
            val checks = withContext(Dispatchers.IO) {
                project.scenes.associate { scene ->
                    scene.sceneNumber to (
                        mediaFiles.hasImage(project.id, scene.sceneNumber) to
                            mediaFiles.hasVideo(project.id, scene.sceneNumber)
                        )
                }
            }
            val hasThumbnail = withContext(Dispatchers.IO) { mediaFiles.hasThumbnail(project.id) }
            _state.update { current ->
                val images = current.images.toMutableMap()
                val videos = current.videos.toMutableMap()
                checks.forEach { (sceneNumber, pair) ->
                    if (images[sceneNumber] !is MediaState.Loading && images[sceneNumber] !is MediaState.Failed) {
                        images[sceneNumber] = if (pair.first) {
                            MediaState.Ready(mediaFiles.imageFile(project.id, sceneNumber).absolutePath)
                        } else {
                            MediaState.Idle
                        }
                    }
                    if (videos[sceneNumber] !is MediaState.Loading && videos[sceneNumber] !is MediaState.Failed) {
                        videos[sceneNumber] = if (pair.second) {
                            MediaState.Ready(mediaFiles.videoFile(project.id, sceneNumber).absolutePath)
                        } else {
                            MediaState.Idle
                        }
                    }
                }
                val thumb = if (current.thumbnail is MediaState.Loading || current.thumbnail is MediaState.Failed) {
                    current.thumbnail
                } else if (hasThumbnail) {
                    MediaState.Ready(mediaFiles.thumbnailFile(project.id).absolutePath)
                } else {
                    MediaState.Idle
                }
                current.copy(images = images, videos = videos, thumbnail = thumb)
            }
        }
    }

    fun generateThumbnail() {
        val project = _state.value.project ?: return
        if (_state.value.thumbnail is MediaState.Loading) return
        if (!isOnline()) {
            _state.update { it.copy(error = "Aplikasi ini wajib online. Sambungkan internet lalu coba lagi.") }
            return
        }
        if (!_state.value.settings.canGenerateImages) {
            _state.update { it.copy(error = "Isi API key untuk membuat thumbnail.") }
            return
        }
        _state.update { it.copy(thumbnail = MediaState.Loading) }
        viewModelScope.launch {
            try {
                val file = repository.generateThumbnail(project, _state.value.castPhotos)
                _state.update {
                    it.copy(thumbnail = MediaState.Ready(file.absolutePath), message = "Thumbnail selesai.")
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        thumbnail = MediaState.Failed(error.message ?: "Gagal membuat thumbnail."),
                        error = error.message ?: "Gagal membuat thumbnail."
                    )
                }
            }
        }
    }

    fun generateSceneImage(sceneNumber: Int) {
        val project = _state.value.project ?: return
        val scene = project.scenes.firstOrNull { it.sceneNumber == sceneNumber } ?: return
        if (_state.value.images[sceneNumber] is MediaState.Loading) return
        if (!isOnline()) {
            _state.update { it.copy(error = "Aplikasi ini wajib online. Sambungkan internet lalu coba lagi.") }
            return
        }
        if (!_state.value.settings.canGenerateImages) {
            _state.update { it.copy(error = "Isi API key untuk membuat gambar.") }
            return
        }
        setImageState(sceneNumber, MediaState.Loading)
        viewModelScope.launch {
            try {
                val file = repository.generateSceneImage(
                    project = project,
                    scene = scene,
                    castPhotos = _state.value.castPhotos
                )
                setImageState(sceneNumber, MediaState.Ready(file.absolutePath))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                setImageState(
                    sceneNumber,
                    MediaState.Failed(error.message ?: "Gagal membuat gambar.")
                )
                _state.update {
                    it.copy(error = "Scene $sceneNumber: ${error.message ?: "gagal membuat gambar."}")
                }
            }
        }
    }

    fun generateEpisodeImages(episodeNumber: Int) {
        val project = _state.value.project ?: return
        val episode = project.blueprint.episodes.firstOrNull { it.episodeNumber == episodeNumber }
            ?: return
        if (episodeJob?.isActive == true) {
            _state.update { it.copy(message = "Pembuatan gambar episode masih berjalan.") }
            return
        }
        if (!isOnline()) {
            _state.update {
                it.copy(error = "Aplikasi ini wajib online. Sambungkan internet lalu coba lagi.")
            }
            return
        }
        if (!_state.value.settings.canGenerateImages) {
            _state.update { it.copy(error = "Isi API key untuk membuat gambar.") }
            return
        }
        episodeJob = viewModelScope.launch {
            val scenes = project.scenes.filter { it.sceneNumber in episode.startScene..episode.endScene }
            var failures = 0
            scenes.forEach { scene ->
                if (mediaFiles.hasImage(project.id, scene.sceneNumber)) {
                    setImageState(
                        scene.sceneNumber,
                        MediaState.Ready(
                            mediaFiles.imageFile(project.id, scene.sceneNumber).absolutePath
                        )
                    )
                    return@forEach
                }
                setImageState(scene.sceneNumber, MediaState.Loading)
                try {
                    val file = repository.generateSceneImage(project, scene, _state.value.castPhotos)
                    setImageState(scene.sceneNumber, MediaState.Ready(file.absolutePath))
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Exception) {
                    failures++
                    setImageState(
                        scene.sceneNumber,
                        MediaState.Failed(error.message ?: "Gagal membuat gambar.")
                    )
                }
            }
            _state.update {
                it.copy(
                    message = if (failures == 0) {
                        "Gambar episode $episodeNumber selesai."
                    } else {
                        "Gambar episode $episodeNumber selesai dengan $failures scene gagal."
                    }
                )
            }
        }
    }

    fun generateSceneVideo(sceneNumber: Int) {
        val project = _state.value.project ?: return
        if (_state.value.videos[sceneNumber] is MediaState.Loading) return
        if (!isOnline()) {
            _state.update { it.copy(error = "Aplikasi ini wajib online. Sambungkan internet lalu coba lagi.") }
            return
        }
        if (!_state.value.settings.canGenerateVideo) {
            _state.update {
                it.copy(
                    error = "Video memerlukan API key Gemini karena model Gemini Omni hanya tersedia di Gemini."
                )
            }
            return
        }

        setVideoState(sceneNumber, MediaState.Loading)
        setVideoProgress(sceneNumber, 0)
        val name = VideoWorker.uniqueName(project.id, sceneNumber)
        val request = OneTimeWorkRequestBuilder<VideoWorker>()
            .setInputData(
                workDataOf(
                    VideoWorker.KEY_PROJECT_ID to project.id,
                    VideoWorker.KEY_SCENE_NUMBER to sceneNumber
                )
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .addTag(name)
            .build()
        workManager.enqueueUniqueWork(name, ExistingWorkPolicy.KEEP, request)
        observedVideos.remove(name)
        observeVideoWork(project.id, sceneNumber)
        _state.update { it.copy(message = "Video scene $sceneNumber sedang dibuat di latar belakang.") }
    }

    fun exportImage(sceneNumber: Int) {
        val project = _state.value.project ?: return
        val file = mediaFiles.imageFile(project.id, sceneNumber)
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
            if (bytes == null) {
                _state.update { it.copy(error = "Gambar belum tersedia.") }
                return@launch
            }
            val name = "${sanitizeFileName(project.title)}_scene_" +
                "${sceneNumber.toString().padStart(3, '0')}.${file.extension.ifBlank { "png" }}"
            val uri = mediaFiles.exportToDownloads(name, imageMimeType(file), bytes)
            _state.update {
                it.copy(
                    message = if (uri != null) {
                        "Gambar disimpan ke folder Download/CinePrompt AI."
                    } else {
                        "Gagal menyimpan gambar."
                    }
                )
            }
        }
    }

    fun exportThumbnail() {
        val project = _state.value.project ?: return
        val file = mediaFiles.thumbnailFile(project.id)
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
            if (bytes == null) {
                _state.update { it.copy(error = "Thumbnail belum tersedia.") }
                return@launch
            }
            val name = "${sanitizeFileName(project.title)}_thumbnail.${file.extension.ifBlank { "png" }}"
            val uri = mediaFiles.exportToDownloads(name, imageMimeType(file), bytes)
            _state.update {
                it.copy(
                    message = if (uri != null) {
                        "Thumbnail disimpan ke folder Download/CinePrompt AI."
                    } else {
                        "Gagal menyimpan thumbnail."
                    }
                )
            }
        }
    }

    fun exportVideo(sceneNumber: Int) {
        val project = _state.value.project ?: return
        val file = mediaFiles.videoFile(project.id, sceneNumber)
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
            if (bytes == null) {
                _state.update { it.copy(error = "Video belum tersedia.") }
                return@launch
            }
            val name = "${sanitizeFileName(project.title)}_scene_${sceneNumber.toString().padStart(3, '0')}.mp4"
            val uri = mediaFiles.exportToDownloads(name, "video/mp4", bytes)
            _state.update {
                it.copy(
                    message = if (uri != null) {
                        "Video disimpan ke folder Download/CinePrompt AI."
                    } else {
                        "Gagal menyimpan video."
                    }
                )
            }
        }
    }

    fun exportScript() {
        val project = _state.value.project ?: return
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                ScriptFormatter.fullScript(project).toByteArray(Charsets.UTF_8)
            }
            val name = "${sanitizeFileName(project.title)}_naskah.txt"
            val uri = mediaFiles.exportToDownloads(name, "text/plain", content)
            _state.update {
                it.copy(
                    message = if (uri != null) {
                        "Naskah disimpan ke folder Download/CinePrompt AI."
                    } else {
                        "Gagal menyimpan naskah."
                    }
                )
            }
        }
    }

    fun scriptText(): String {
        val project = _state.value.project ?: return ""
        return ScriptFormatter.fullScript(project)
    }

    fun sceneText(sceneNumber: Int): String {
        val project = _state.value.project ?: return ""
        val scene = project.scenes.firstOrNull { it.sceneNumber == sceneNumber } ?: return ""
        return ScriptFormatter.sceneText(scene, project.dialogueLanguage)
    }

    fun saveSettings(
        geminiKey: String,
        grokKey: String,
        provider: AiProvider,
        grokModel: String,
        videoModel: String
    ) {
        viewModelScope.launch {
            _state.update { it.copy(settingsBusy = true, testResult = null) }
            settingsStore.saveKeys(geminiKey, grokKey)
            settingsStore.saveProvider(provider)
            settingsStore.saveGrokModel(grokModel)
            settingsStore.saveVideoModel(videoModel)
            val settings = AppSettings(
                geminiKey = geminiKey.trim(),
                grokKey = grokKey.trim(),
                provider = provider,
                grokModel = grokModel,
                videoModel = videoModel
            )
            _state.update {
                it.copy(
                    settings = settings,
                    settingsBusy = false,
                    message = "Pengaturan disimpan."
                )
            }
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _state.update { it.copy(settingsBusy = true, testResult = null) }
            try {
                val result = repository.testConnection(_state.value.settings)
                _state.update { it.copy(settingsBusy = false, testResult = result) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        settingsBusy = false,
                        testResult = error.message ?: "Koneksi gagal."
                    )
                }
            }
        }
    }

    fun saveAndTest(
        geminiKey: String,
        grokKey: String,
        provider: AiProvider,
        grokModel: String,
        videoModel: String
    ) {
        viewModelScope.launch {
            _state.update { it.copy(settingsBusy = true, testResult = null) }
            settingsStore.saveKeys(geminiKey, grokKey)
            settingsStore.saveProvider(provider)
            settingsStore.saveGrokModel(grokModel)
            settingsStore.saveVideoModel(videoModel)
            val settings = AppSettings(
                geminiKey = geminiKey.trim(),
                grokKey = grokKey.trim(),
                provider = provider,
                grokModel = grokModel,
                videoModel = videoModel
            )
            _state.update { it.copy(settings = settings) }
            try {
                val result = repository.testConnection(settings)
                _state.update {
                    it.copy(
                        settingsBusy = false,
                        testResult = result,
                        message = "Pengaturan disimpan."
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        settingsBusy = false,
                        testResult = error.message ?: "Koneksi gagal.",
                        message = "Pengaturan disimpan, tetapi tes koneksi gagal."
                    )
                }
            }
        }
    }

    fun openScreen(screen: Screen) {
        if (screen == Screen.RESULT && _state.value.project == null) return
        _state.update { it.copy(screen = screen) }
        if (screen == Screen.PROJECTS) refreshProjects()
        if (screen == Screen.RESULT) refreshMedia()
    }

    fun newProject() {
        _state.update {
            it.copy(
                screen = Screen.STUDIO,
                project = null,
                images = emptyMap(),
                videos = emptyMap(),
                videoProgress = emptyMap(),
                thumbnail = MediaState.Idle,
                castPhotos = emptyList(),
                error = null
            )
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    fun clearTestResult() {
        _state.update { it.copy(testResult = null) }
    }

    private fun setImageState(sceneNumber: Int, state: MediaState) {
        _state.update { it.copy(images = it.images + (sceneNumber to state)) }
    }

    private fun setVideoState(sceneNumber: Int, state: MediaState) {
        _state.update { it.copy(videos = it.videos + (sceneNumber to state)) }
    }

    private fun setVideoProgress(sceneNumber: Int, percent: Int) {
        _state.update { it.copy(videoProgress = it.videoProgress + (sceneNumber to percent)) }
    }

    private fun observeVideoWork(projectId: String, sceneNumber: Int) {
        val name = VideoWorker.uniqueName(projectId, sceneNumber)
        if (!observedVideos.add(name)) return
        viewModelScope.launch {
            try {
                while (true) {
                    val infos = withContext(Dispatchers.IO) {
                        runCatching {
                            workManager.getWorkInfosForUniqueWork(name).get()
                        }.getOrDefault(emptyList())
                    }
                    val info = infos.firstOrNull() ?: break
                    handleVideoInfo(projectId, sceneNumber, info)
                    if (info.state == WorkInfo.State.SUCCEEDED ||
                        info.state == WorkInfo.State.FAILED ||
                        info.state == WorkInfo.State.CANCELLED
                    ) {
                        break
                    }
                    delay(2_000)
                }
            } finally {
                observedVideos.remove(name)
            }
        }
    }

    private fun handleVideoInfo(projectId: String, sceneNumber: Int, info: WorkInfo) {
        when (info.state) {
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> {
                setVideoState(sceneNumber, MediaState.Loading)
            }
            WorkInfo.State.RUNNING -> {
                setVideoState(sceneNumber, MediaState.Loading)
                setVideoProgress(
                    sceneNumber,
                    info.progress.getInt(VideoWorker.KEY_PROGRESS, 0)
                )
            }
            WorkInfo.State.SUCCEEDED -> {
                val path = info.outputData.getString(VideoWorker.KEY_PATH)
                    ?: mediaFiles.videoFile(projectId, sceneNumber).absolutePath
                setVideoProgress(sceneNumber, 100)
                setVideoState(sceneNumber, MediaState.Ready(path))
                _state.update {
                    it.copy(message = "Video scene $sceneNumber selesai.")
                }
            }
            WorkInfo.State.FAILED -> {
                val error = info.outputData.getString(VideoWorker.KEY_ERROR)
                    ?: "Gagal membuat video."
                setVideoState(sceneNumber, MediaState.Failed(error))
                _state.update { it.copy(error = "Scene $sceneNumber: $error") }
            }
            WorkInfo.State.CANCELLED -> {
                setVideoState(sceneNumber, MediaState.Idle)
            }
        }
    }

    private fun decodePhoto(uri: Uri): CastPhoto? {
        val resolver = getApplication<Application>().contentResolver
        val displayName = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.substringBeforeLast('.')?.trim().orEmpty()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1280 || bounds.outHeight / sampleSize > 1280) {
            sampleSize *= 2
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        } ?: return null

        val rotation = resolver.openInputStream(uri)?.use { stream ->
            runCatching { ExifInterface(stream).rotationDegrees }.getOrDefault(0)
        } ?: 0

        val oriented = if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                .also { if (it !== bitmap) bitmap.recycle() }
        } else {
            bitmap
        }

        val output = ByteArrayOutputStream()
        oriented.compress(Bitmap.CompressFormat.JPEG, 85, output)
        oriented.recycle()

        return CastPhoto(
            name = displayName.ifBlank { "Pemeran" },
            mimeType = "image/jpeg",
            base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP),
            previewUri = uri.toString()
        )
    }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\n\\r]"), "_").trim().take(60).ifBlank { "cineprompt" }

    private fun imageMimeType(file: File): String = when (file.extension.lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "image/png"
    }

    private fun isOnline(): Boolean {
        val manager = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        super.onCleared()
    }
}
