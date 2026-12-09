package com.kdsmedia.cineprompt

import com.kdsmedia.cineprompt.data.model.Bible
import com.kdsmedia.cineprompt.data.model.CastPhotoRef
import com.kdsmedia.cineprompt.data.model.CharacterProfile
import com.kdsmedia.cineprompt.data.model.LocationProfile
import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.Scene
import com.kdsmedia.cineprompt.data.model.StudioForm
import com.kdsmedia.cineprompt.domain.ApiKeyPackages
import com.kdsmedia.cineprompt.domain.BlueprintCalculator
import com.kdsmedia.cineprompt.domain.FallbackScenes
import com.kdsmedia.cineprompt.domain.ScriptFormatter
import com.kdsmedia.cineprompt.domain.TextSanitizer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    private val durations = listOf(1, 2, 3, 5, 10, 15, 30, 60, 120)

    @Test
    fun blueprintCoversEverySceneExactlyOnce() {
        durations.forEach { minutes ->
            val blueprint = BlueprintCalculator.forDuration(minutes)
            assertEquals(minutes * 6, blueprint.totalScenes)
            assertEquals(blueprint.totalScenes, blueprint.episodes.sumOf { it.sceneCount })
            assertEquals(1, blueprint.episodes.first().startScene)
            assertEquals(blueprint.totalScenes, blueprint.episodes.last().endScene)
            blueprint.episodes.zipWithNext().forEach { (current, next) ->
                assertEquals(current.endScene + 1, next.startScene)
            }
            (1..blueprint.totalScenes).forEach { scene ->
                val expected = blueprint.episodes
                    .first { scene in it.startScene..it.endScene }
                    .episodeNumber
                assertEquals(expected, blueprint.episodeOf(scene))
            }
        }
    }

    @Test
    fun fallbackScenesFillRequestedRange() {
        val form = StudioForm(story = "Seorang nelayan menemukan botol pesan di pantai.")
        val blueprint = BlueprintCalculator.forDuration(1)
        val bible = Bible(
            title = "Pesan di Pantai",
            synopsis = "Nelayan menemukan pesan lama.",
            characters = listOf(
                CharacterProfile("Bima", "Pria 40 tahun", "Kemeja biru lusuh")
            ),
            locations = listOf(
                LocationProfile("Pantai", "Pasir putih, perahu kayu di kiri")
            )
        )
        val scenes = FallbackScenes.forBatch(bible, blueprint, form, 1, 6)
        assertEquals(6, scenes.size)
        assertEquals((1..6).toList(), scenes.map { it.sceneNumber })
        scenes.forEach { scene ->
            assertTrue(scene.videoPrompt.isNotBlank())
            assertTrue(scene.dialog.isNotBlank())
            assertEquals(10, scene.durationSeconds)
        }
    }

    @Test
    fun sanitizerRemovesUnsafeWords() {
        val text = TextSanitizer.sanitize("Dia membawa pisau dan berdarah setelah berkelahi.")
        assertTrue(!text.contains("pisau", ignoreCase = true))
        assertTrue(!text.contains("berdarah", ignoreCase = true))
        assertTrue(!text.contains("berkelahi", ignoreCase = true))
    }

    @Test
    fun apiKeyPackagesBuildCompleteWhatsAppOrder() {
        assertEquals(listOf(7, 15, 30), ApiKeyPackages.options.map { it.days })
        assertEquals(listOf(126_000, 270_000, 540_000), ApiKeyPackages.options.map { it.price })
        assertEquals("Rp 126.000", ApiKeyPackages.options.first().priceRupiah)

        val pkg = ApiKeyPackages.options[1]
        val message = ApiKeyPackages.orderMessage(pkg, 1_765_000_000_000L)

        assertTrue(message.contains("Paket: 15 Hari"))
        assertTrue(message.contains("Layanan: Grok Premium"))
        assertTrue(message.contains("Harga: Rp 270.000"))
        assertTrue(message.contains("ID Order: CP-"))
        assertTrue(message.contains("Aplikasi: CinePrompt AI"))
        assertTrue(message.contains("Waktu: "))
    }

    @Test
    fun projectJsonRoundTripKeepsAllScenesAndCast() {
        val blueprint = BlueprintCalculator.forDuration(1)
        val scenes = (1..6).map { number ->
            Scene(
                sceneNumber = number,
                episodeNumber = 1,
                locationName = "Pantai",
                timeOfDay = "Pagi",
                cameraShot = "Medium Shot",
                shotCategory = "Medium Shot",
                charactersPresent = listOf("Bima"),
                outfitState = "Kemeja biru",
                locationPropsState = "Perahu kayu",
                actionDescription = "Bima berjalan di pantai.",
                dialog = "Pesan ini dari siapa?",
                videoPrompt = "Cinematic shot of Bima on the beach."
            )
        }
        val project = Project(
            id = "proj_test",
            title = "Pesan di Pantai",
            synopsis = "Nelayan menemukan pesan lama.",
            country = "Indonesia",
            dialogueLanguage = "Bahasa Indonesia",
            aspectRatio = "16:9",
            genre = "Drama Keluarga & Emosional",
            characterStyle = "21. LIVE ACTION",
            visualStyle = "Natural Feature Film Lighting",
            durationMinutes = 1,
            blueprint = blueprint,
            characters = listOf(CharacterProfile("Bima", "Pria 40 tahun", "Kemeja biru")),
            locations = listOf(LocationProfile("Pantai", "Pasir putih")),
            castPhotos = listOf(CastPhotoRef("Bima", "/tmp/bima.jpg")),
            scenes = scenes,
            createdAt = 1L,
            updatedAt = 2L
        )

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val encoded = json.encodeToString(Project.serializer(), project)
        val decoded = json.decodeFromString(Project.serializer(), encoded)

        assertEquals(project, decoded)
        assertEquals(6, decoded.scenes.size)
        assertEquals(1, decoded.castPhotos.size)

        val script = ScriptFormatter.fullScript(decoded)
        assertTrue(script.contains("Pesan di Pantai"))
        assertTrue(script.contains("SCENE 001"))
        assertTrue(script.contains("SCENE 006"))
    }
}
