package com.kdsmedia.cineprompt.data.model

import com.kdsmedia.cineprompt.domain.Blueprint
import kotlinx.serialization.Serializable

@Serializable
data class CharacterProfile(
    val name: String = "",
    val appearance: String = "",
    val outfitLock: String = ""
)

@Serializable
data class LocationProfile(
    val locationName: String = "",
    val architectureAndPropsLock: String = ""
)

@Serializable
data class EpisodeOutline(
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",
    val summary: String = ""
)

@Serializable
data class Scene(
    val sceneNumber: Int = 0,
    val episodeNumber: Int = 0,
    val durationSeconds: Int = 10,
    val locationName: String = "",
    val timeOfDay: String = "",
    val cameraShot: String = "",
    val shotCategory: String = "",
    val charactersPresent: List<String> = emptyList(),
    val outfitState: String = "",
    val locationPropsState: String = "",
    val actionDescription: String = "",
    val hook: String = "",
    val transition: String = "",
    val extras: String = "",
    val continuityNote: String = "",
    val dialog: String = "",
    val videoPrompt: String = ""
)

@Serializable
data class Bible(
    val title: String = "",
    val synopsis: String = "",
    val characters: List<CharacterProfile> = emptyList(),
    val locations: List<LocationProfile> = emptyList(),
    val episodeOutlines: List<EpisodeOutline> = emptyList()
)

@Serializable
data class CastPhotoRef(
    val name: String = "",
    val path: String = "",
    val mimeType: String = "image/jpeg"
)

@Serializable
data class Project(
    val id: String,
    val title: String,
    val synopsis: String,
    val country: String,
    val dialogueLanguage: String,
    val aspectRatio: String,
    val genre: String,
    val characterStyle: String,
    val visualStyle: String,
    val durationMinutes: Int,
    val blueprint: Blueprint,
    val characters: List<CharacterProfile> = emptyList(),
    val locations: List<LocationProfile> = emptyList(),
    val episodeOutlines: List<EpisodeOutline> = emptyList(),
    val castPhotos: List<CastPhotoRef> = emptyList(),
    val scenes: List<Scene> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun summary(): ProjectSummary = ProjectSummary(
        id = id,
        title = title,
        country = country,
        dialogueLanguage = dialogueLanguage,
        genre = genre,
        characterStyle = characterStyle,
        durationMinutes = durationMinutes,
        episodeCount = blueprint.episodesCount,
        sceneCount = scenes.size,
        updatedAt = updatedAt
    )
}

data class ProjectSummary(
    val id: String,
    val title: String,
    val country: String,
    val dialogueLanguage: String,
    val genre: String,
    val characterStyle: String,
    val durationMinutes: Int,
    val episodeCount: Int,
    val sceneCount: Int,
    val updatedAt: Long
)

@Serializable
data class StudioForm(
    val story: String = "",
    val durationMinutes: Int = 3,
    val country: String = "Indonesia",
    val dialogueLanguage: String = "Bahasa Indonesia",
    val customLanguage: String = "",
    val aspectRatio: String = "16:9",
    val genre: String = "Drama Keluarga & Emosional",
    val characterStyle: String = "21. LIVE ACTION",
    val visualStyle: String = ""
) {
    val effectiveLanguage: String
        get() = if (dialogueLanguage == CUSTOM_LANGUAGE) {
            customLanguage.ifBlank { "Bahasa Indonesia" }
        } else {
            dialogueLanguage
        }

    companion object {
        const val CUSTOM_LANGUAGE = "OTHER"
    }
}

enum class AiProvider { AUTO, GEMINI, GROK }

data class AppSettings(
    val geminiKey: String = "",
    val grokKey: String = "",
    val provider: AiProvider = AiProvider.AUTO,
    val grokModel: String = "grok-4-7",
    val videoModel: String = "gemini-omni-1.1-flash"
) {
    val hasGemini: Boolean get() = geminiKey.isNotBlank()
    val hasGrok: Boolean get() = grokKey.isNotBlank()

    fun useGrokForText(): Boolean = when (provider) {
        AiProvider.GROK -> hasGrok
        AiProvider.GEMINI -> false
        AiProvider.AUTO -> !hasGemini && hasGrok
    }

    fun useGrokForMedia(): Boolean = when (provider) {
        AiProvider.GROK -> hasGrok
        AiProvider.GEMINI -> false
        AiProvider.AUTO -> !hasGemini && hasGrok
    }

    val canGenerateText: Boolean
        get() = when (provider) {
            AiProvider.AUTO -> hasGemini || hasGrok
            AiProvider.GEMINI -> hasGemini
            AiProvider.GROK -> hasGrok
        }

    val canGenerateImages: Boolean get() = canGenerateText

    // Video is produced by Gemini Omni only; a Grok key cannot create video.
    val canGenerateVideo: Boolean get() = hasGemini
}

data class GenerationProgress(
    val stage: String,
    val percent: Int
)

data class CastPhoto(
    val name: String,
    val mimeType: String,
    val base64: String,
    val previewUri: String
)

class MissingApiKeyException(message: String) : Exception(message)

sealed interface MediaState {
    data object Idle : MediaState
    data object Loading : MediaState
    data class Ready(val path: String) : MediaState
    data class Failed(val message: String) : MediaState
}
