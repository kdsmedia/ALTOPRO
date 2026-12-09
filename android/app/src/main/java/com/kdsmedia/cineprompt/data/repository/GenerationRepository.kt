package com.kdsmedia.cineprompt.data.repository

import android.content.Context
import android.util.Base64
import com.kdsmedia.cineprompt.data.local.ProjectStore
import com.kdsmedia.cineprompt.data.local.SettingsStore
import com.kdsmedia.cineprompt.data.model.AppSettings
import com.kdsmedia.cineprompt.data.model.Bible
import com.kdsmedia.cineprompt.data.model.CastPhoto
import com.kdsmedia.cineprompt.data.model.CastPhotoRef
import com.kdsmedia.cineprompt.data.model.CharacterProfile
import com.kdsmedia.cineprompt.data.model.EpisodeOutline
import com.kdsmedia.cineprompt.data.model.GenerationProgress
import com.kdsmedia.cineprompt.data.model.LocationProfile
import com.kdsmedia.cineprompt.data.model.MissingApiKeyException
import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.Scene
import com.kdsmedia.cineprompt.data.model.StudioForm
import com.kdsmedia.cineprompt.data.remote.GeminiClient
import com.kdsmedia.cineprompt.data.remote.GeneratedImage
import com.kdsmedia.cineprompt.data.remote.GrokClient
import com.kdsmedia.cineprompt.data.remote.HttpService
import com.kdsmedia.cineprompt.data.remote.ReferenceImage
import com.kdsmedia.cineprompt.domain.Blueprint
import com.kdsmedia.cineprompt.domain.BlueprintCalculator
import com.kdsmedia.cineprompt.domain.FallbackScenes
import com.kdsmedia.cineprompt.domain.Prompts
import com.kdsmedia.cineprompt.domain.StyleCatalog
import com.kdsmedia.cineprompt.domain.TextSanitizer
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.coroutines.coroutineContext

class GenerationRepository(
    context: Context,
    private val settingsStore: SettingsStore,
    private val projectStore: ProjectStore,
    private val mediaFiles: MediaFiles,
    http: HttpService = HttpService()
) {
    private val gemini = GeminiClient(http)
    private val grok = GrokClient(http)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Serializable
    private data class SceneBatch(val scenes: List<Scene> = emptyList())

    suspend fun generateProject(
        form: StudioForm,
        castPhotos: List<CastPhoto>,
        onProgress: (GenerationProgress) -> Unit
    ): Project {
        val story = TextSanitizer.sanitize(form.story).trim()
        if (story.length < 10) {
            throw IllegalArgumentException("Ide cerita terlalu pendek. Tulis minimal satu kalimat.")
        }

        val settings = settingsStore.settings.first()
        requireTextKey(settings)

        val castNames = castPhotos.map { it.name }
        val style = StyleCatalog.get(form.characterStyle)
        val visualStyle = form.visualStyle.ifBlank { style.cinematography.firstOrNull().orEmpty() }
        val blueprint = BlueprintCalculator.forDuration(form.durationMinutes)
        val safeForm = form.copy(story = story, visualStyle = visualStyle)

        onProgress(GenerationProgress("Menyusun Master Production Bible...", 8))
        val bibleRaw = generateTextJson(
            settings = settings,
            userPrompt = Prompts.bible(safeForm, blueprint, style, castNames),
            schema = Prompts.BIBLE_SCHEMA
        )
        val bible = sanitizeBible(
            runCatching { json.decodeFromString(Bible.serializer(), bibleRaw) }
                .getOrElse {
                    throw IllegalStateException(
                        "Format Master Bible dari AI tidak bisa dibaca. Coba lagi.",
                        it
                    )
                },
            blueprint.episodesCount
        )
        if (bible.characters.isEmpty() || bible.locations.isEmpty()) {
            throw IllegalStateException("AI tidak mengembalikan karakter atau lokasi. Coba lagi.")
        }

        val scenes = mutableListOf<Scene>()
        val batchSize = 12
        var start = 1
        val totalBatches = (blueprint.totalScenes + batchSize - 1) / batchSize
        var batchIndex = 0

        while (start <= blueprint.totalScenes) {
            coroutineContext.ensureActive()
            val end = minOf(start + batchSize - 1, blueprint.totalScenes)
            batchIndex++
            val percent = 12 + ((batchIndex - 1) * 78 / totalBatches)
            onProgress(
                GenerationProgress(
                    "Menulis scene $start–$end dari ${blueprint.totalScenes}...",
                    percent
                )
            )

            val expectedCount = end - start + 1
            var parsed = requestSceneBatch(settings, safeForm, blueprint, bible, start, end)
            if (parsed.scenes.size != expectedCount) {
                onProgress(
                    GenerationProgress("Mengulang scene $start–$end...", percent)
                )
                parsed = requestSceneBatch(settings, safeForm, blueprint, bible, start, end)
            }
            if (parsed.scenes.isEmpty()) {
                throw IllegalStateException("AI tidak mengembalikan scene untuk rentang $start–$end.")
            }

            val byNumber = parsed.scenes
                .filter { it.sceneNumber in start..end }
                .associateBy { it.sceneNumber }
            val fallback = FallbackScenes.forBatch(bible, blueprint, safeForm, start, end)
            (start..end).forEachIndexed { index, number ->
                val candidate = byNumber[number]
                    ?: parsed.scenes.getOrNull(index)
                    ?: fallback[index]
                scenes += sanitizeScene(candidate)
                    .fillFrom(fallback[index])
                    .copy(
                        sceneNumber = number,
                        episodeNumber = blueprint.episodeOf(number)
                    )
            }
            start = end + 1
        }

        onProgress(GenerationProgress("Menyimpan proyek...", 95))
        val now = System.currentTimeMillis()
        val projectId = projectStore.newId()
        val savedCast = castPhotos.mapIndexedNotNull { index, photo ->
            val bytes = runCatching {
                Base64.decode(photo.base64, Base64.DEFAULT)
            }.getOrNull() ?: return@mapIndexedNotNull null
            val file = mediaFiles.castPhotoFile(projectId, index + 1)
            mediaFiles.write(file, bytes)
            CastPhotoRef(name = photo.name, path = file.absolutePath, mimeType = photo.mimeType)
        }
        val project = Project(
            id = projectId,
            title = bible.title.ifBlank { "Film Tanpa Judul" },
            synopsis = bible.synopsis,
            country = form.country,
            dialogueLanguage = form.effectiveLanguage,
            aspectRatio = form.aspectRatio,
            genre = form.genre,
            characterStyle = form.characterStyle,
            visualStyle = visualStyle,
            durationMinutes = blueprint.totalMinutes,
            blueprint = blueprint,
            characters = bible.characters,
            locations = bible.locations,
            episodeOutlines = bible.episodeOutlines,
            castPhotos = savedCast,
            scenes = scenes,
            createdAt = now,
            updatedAt = now
        )
        projectStore.save(project)
        onProgress(GenerationProgress("Selesai.", 100))
        return project
    }

    suspend fun generateSceneImage(
        project: Project,
        scene: Scene,
        castPhotos: List<CastPhoto> = emptyList()
    ): File {
        val settings = settingsStore.settings.first()
        requireImageKey(settings)
        val style = StyleCatalog.get(project.characterStyle)
        val prompt = imagePrompt(project, scene, style.description)
        val references = collectSceneReferences(project, scene, castPhotos)
        val image = if (settings.useGrokForMedia()) {
            grok.generateImage(settings.grokKey, prompt)
        } else {
            gemini.generateImage(settings.geminiKey, prompt, references, project.aspectRatio)
        }
        val file = mediaFiles.writeImage(project.id, scene.sceneNumber, image)
        return file
    }

    suspend fun generateThumbnail(project: Project, castPhotos: List<CastPhoto>): File {
        val settings = settingsStore.settings.first()
        requireImageKey(settings)
        val style = StyleCatalog.get(project.characterStyle)
        val cast = project.characters.joinToString("; ") { "${it.name}: ${it.appearance}" }
        val prompt = buildString {
            append("Cinematic movie poster key art for \"${project.title}\". ")
            append("${project.synopsis} ")
            append("Characters: $cast. ")
            append("${project.characterStyle} — ${style.description} ")
            append("Visual style: ${project.visualStyle}. ")
            append("${project.genre} film, ${project.country} setting, dramatic composition, ")
            append("no text, no watermark, no subtitles, safe for general audience.")
        }.take(4_000)
        val references = castPhotos.take(3).map { ReferenceImage(it.mimeType, it.base64) }
        val image = if (settings.useGrokForMedia()) {
            grok.generateImage(settings.grokKey, prompt)
        } else {
            gemini.generateImage(settings.geminiKey, prompt, references, project.aspectRatio)
        }
        val file = mediaFiles.writeThumbnail(project.id, image)
        return file
    }

    suspend fun generateSceneVideo(
        project: Project,
        scene: Scene,
        onProgress: (Int) -> Unit = {}
    ): File {
        val settings = settingsStore.settings.first()
        requireVideoKey(settings)
        val prompt = buildString {
            append(scene.videoPrompt.ifBlank { scene.actionDescription })
            append(" Shot at ${scene.locationName}, ${scene.timeOfDay}.")
            append(" Keep outfits locked: ${scene.outfitState}.")
            append(" Keep location and props locked: ${scene.locationPropsState}.")
            append(" Exactly 10 seconds, smooth cinematic motion, no text, no subtitles, no watermark.")
        }.take(4_000)

        onProgress(10)
        val reference = mediaFiles.imageFile(project.id, scene.sceneNumber)
            .takeIf { it.exists() }
            ?.let { file ->
                mediaFiles.readBase64(file)?.let { ReferenceImage(mediaFiles.mimeTypeOf(file), it) }
            }

        onProgress(25)
        val video = gemini.generateVideo(
            apiKey = settings.geminiKey,
            model = settings.videoModel,
            prompt = prompt,
            reference = reference,
            aspectRatio = project.aspectRatio
        )
        onProgress(85)
        val file = mediaFiles.videoFile(project.id, scene.sceneNumber)
        mediaFiles.write(file, video.bytes)
        onProgress(100)
        return file
    }

    suspend fun testConnection(settings: AppSettings): String {
        val results = mutableListOf<String>()
        if (settings.hasGemini) {
            results += runCatching { gemini.testConnection(settings.geminiKey) }
                .getOrElse { "Gemini gagal: ${it.message ?: "tidak diketahui"}" }
        }
        if (settings.hasGrok) {
            results += runCatching { grok.testConnection(settings.grokKey) }
                .getOrElse { "Grok gagal: ${it.message ?: "tidak diketahui"}" }
        }
        if (results.isEmpty()) {
            throw MissingApiKeyException("Isi API key terlebih dahulu.")
        }
        return results.joinToString("\n")
    }

    private suspend fun requestSceneBatch(
        settings: AppSettings,
        form: StudioForm,
        blueprint: Blueprint,
        bible: Bible,
        start: Int,
        end: Int
    ): SceneBatch {
        val raw = generateTextJson(
            settings = settings,
            userPrompt = Prompts.batch(form, blueprint, bible, start, end),
            schema = Prompts.BATCH_SCHEMA
        )
        return runCatching { json.decodeFromString(SceneBatch.serializer(), raw) }
            .getOrElse {
                throw IllegalStateException(
                    "Format scene $start–$end dari AI tidak bisa dibaca. Coba lagi.",
                    it
                )
            }
    }

    private suspend fun generateTextJson(
        settings: AppSettings,
        userPrompt: String,
        schema: String
    ): String {
        return if (settings.useGrokForText()) {
            grok.generateJson(
                apiKey = settings.grokKey,
                model = settings.grokModel,
                systemPrompt = "Anda adalah showrunner film profesional. Balas HANYA dengan JSON valid " +
                    "yang mengikuti skema berikut, tanpa penjelasan dan tanpa markdown:\n$schema",
                userPrompt = userPrompt
            )
        } else {
            gemini.generateJson(
                apiKey = settings.geminiKey,
                prompt = userPrompt,
                schemaJson = schema
            )
        }
    }

    private fun requireTextKey(settings: AppSettings) {
        if (!settings.canGenerateText) {
            throw MissingApiKeyException(
                "API key belum diisi. Buka Pengaturan dan masukkan API key Gemini atau Grok."
            )
        }
        if (settings.provider == com.kdsmedia.cineprompt.data.model.AiProvider.GEMINI && !settings.hasGemini) {
            throw MissingApiKeyException("Provider Gemini dipilih, tetapi API key Gemini masih kosong.")
        }
        if (settings.provider == com.kdsmedia.cineprompt.data.model.AiProvider.GROK && !settings.hasGrok) {
            throw MissingApiKeyException("Provider Grok dipilih, tetapi API key Grok masih kosong.")
        }
    }

    private fun requireImageKey(settings: AppSettings) {
        if (!settings.canGenerateImages) {
            throw MissingApiKeyException("Isi API key Gemini atau Grok di Pengaturan untuk membuat gambar.")
        }
        requireTextKey(settings)
    }

    private fun requireVideoKey(settings: AppSettings) {
        if (!settings.hasGemini) {
            throw MissingApiKeyException(
                "Video memerlukan API key Gemini karena model Gemini Omni hanya tersedia di Gemini."
            )
        }
    }

    private fun sanitizeBible(bible: Bible, episodeCount: Int): Bible {
        val characters = bible.characters
            .map {
                CharacterProfile(
                    name = TextSanitizer.sanitize(it.name).trim(),
                    appearance = TextSanitizer.sanitize(it.appearance).trim(),
                    outfitLock = TextSanitizer.sanitize(it.outfitLock).trim()
                )
            }
            .filter { it.name.isNotBlank() }
        val locations = bible.locations
            .map {
                LocationProfile(
                    locationName = TextSanitizer.sanitize(it.locationName).trim(),
                    architectureAndPropsLock = TextSanitizer.sanitize(it.architectureAndPropsLock).trim()
                )
            }
            .filter { it.locationName.isNotBlank() }
        val outlines = (1..episodeCount).map { number ->
            val source = bible.episodeOutlines.firstOrNull { it.episodeNumber == number }
                ?: bible.episodeOutlines.getOrNull(number - 1)
            EpisodeOutline(
                episodeNumber = number,
                episodeTitle = TextSanitizer.sanitize(source?.episodeTitle.orEmpty()).trim()
                    .ifBlank { "Episode $number" },
                summary = TextSanitizer.sanitize(source?.summary.orEmpty()).trim()
            )
        }
        return Bible(
            title = TextSanitizer.sanitize(bible.title).trim(),
            synopsis = TextSanitizer.sanitize(bible.synopsis).trim(),
            characters = characters,
            locations = locations,
            episodeOutlines = outlines
        )
    }

    private fun Scene.fillFrom(fallback: Scene): Scene = copy(
        locationName = locationName.ifBlank { fallback.locationName },
        timeOfDay = timeOfDay.ifBlank { fallback.timeOfDay },
        cameraShot = cameraShot.ifBlank { fallback.cameraShot },
        shotCategory = shotCategory.ifBlank { fallback.shotCategory },
        charactersPresent = charactersPresent.filter { it.isNotBlank() }
            .ifEmpty { fallback.charactersPresent },
        outfitState = outfitState.ifBlank { fallback.outfitState },
        locationPropsState = locationPropsState.ifBlank { fallback.locationPropsState },
        actionDescription = actionDescription.ifBlank { fallback.actionDescription },
        hook = hook.ifBlank { fallback.hook },
        transition = transition.ifBlank { fallback.transition },
        extras = extras.ifBlank { fallback.extras },
        continuityNote = continuityNote.ifBlank { fallback.continuityNote },
        dialog = dialog.ifBlank { fallback.dialog },
        videoPrompt = videoPrompt.ifBlank { fallback.videoPrompt }
    )

    private fun sanitizeScene(scene: Scene): Scene = scene.copy(
        locationName = TextSanitizer.sanitize(scene.locationName).trim(),
        timeOfDay = TextSanitizer.sanitize(scene.timeOfDay).trim(),
        cameraShot = TextSanitizer.sanitize(scene.cameraShot).trim(),
        shotCategory = TextSanitizer.sanitize(scene.shotCategory).trim(),
        charactersPresent = scene.charactersPresent.map { TextSanitizer.sanitize(it).trim() },
        outfitState = TextSanitizer.sanitize(scene.outfitState).trim(),
        locationPropsState = TextSanitizer.sanitize(scene.locationPropsState).trim(),
        actionDescription = TextSanitizer.sanitize(scene.actionDescription).trim(),
        hook = TextSanitizer.sanitize(scene.hook).trim(),
        transition = TextSanitizer.sanitize(scene.transition).trim(),
        extras = TextSanitizer.sanitize(scene.extras).trim(),
        continuityNote = TextSanitizer.sanitize(scene.continuityNote).trim(),
        dialog = TextSanitizer.sanitize(scene.dialog).trim(),
        videoPrompt = TextSanitizer.sanitize(scene.videoPrompt).trim()
    )

    private suspend fun collectSceneReferences(
        project: Project,
        scene: Scene,
        castPhotos: List<CastPhoto>
    ): List<ReferenceImage> {
        val references = mutableListOf<ReferenceImage>()
        val seen = mutableSetOf<String>()

        suspend fun add(file: File, key: String) {
            if (!seen.add(key) || references.size >= 4) return
            mediaFiles.readBase64(file)?.let {
                references += ReferenceImage(mediaFiles.mimeTypeOf(file), it)
            }
        }

        project.scenes.asReversed()
            .firstOrNull { it.sceneNumber < scene.sceneNumber && it.locationName == scene.locationName }
            ?.let { previous ->
                val file = mediaFiles.imageFile(project.id, previous.sceneNumber)
                if (file.exists()) add(file, "loc:${scene.locationName}")
            }

        scene.charactersPresent.forEach { name ->
            project.scenes.firstOrNull {
                it.sceneNumber < scene.sceneNumber && name in it.charactersPresent
            }?.let { first ->
                val file = mediaFiles.imageFile(project.id, first.sceneNumber)
                if (file.exists()) add(file, "char:$name")
            }
            castPhotos.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { photo ->
                if (seen.add("photo:$name") && references.size < 4) {
                    references += ReferenceImage(photo.mimeType, photo.base64)
                }
            }
        }
        return references
    }

    private fun imagePrompt(project: Project, scene: Scene, styleDescription: String): String {
        val cast = scene.charactersPresent.joinToString(" and ").ifBlank { "the main character" }
        return buildString {
            append("Cinematic film still, ${project.aspectRatio} aspect ratio. ")
            append("Style: ${project.characterStyle} — $styleDescription. ")
            append("Cinematography: ${project.visualStyle}. ")
            append("Scene: $cast at ${scene.locationName}, ${scene.timeOfDay}. ")
            append("Action: ${scene.actionDescription} ")
            append("Locked outfits: ${scene.outfitState}. ")
            append("Locked location and props: ${scene.locationPropsState}. ")
            append("Camera: ${scene.cameraShot}. ")
            append("${project.genre} mood, ${project.country} setting, consistent character identity, ")
            append("natural skin tones, detailed textures, no text, no subtitles, no watermark, ")
            append("safe for general audience.")
        }.take(4_000)
    }
}
