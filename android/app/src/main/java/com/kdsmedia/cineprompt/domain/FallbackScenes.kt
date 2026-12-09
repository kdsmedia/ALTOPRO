package com.kdsmedia.cineprompt.domain

import com.kdsmedia.cineprompt.data.model.Bible
import com.kdsmedia.cineprompt.data.model.CharacterProfile
import com.kdsmedia.cineprompt.data.model.LocationProfile
import com.kdsmedia.cineprompt.data.model.Scene
import com.kdsmedia.cineprompt.data.model.StudioForm

object FallbackScenes {
    private val times = listOf("Pagi Hari", "Siang Hari", "Sore Hari", "Senja", "Malam Hari")
    private val shots = listOf("Medium Shot", "Wide Establishing Shot", "Over-the-Shoulder Shot", "Close-Up Emosional", "Tracking Shot")

    fun forBatch(
        bible: Bible,
        blueprint: Blueprint,
        form: StudioForm,
        startScene: Int,
        endScene: Int
    ): List<Scene> {
        val characters = bible.characters.ifEmpty {
            listOf(
                CharacterProfile(
                    name = "Tokoh Utama",
                    appearance = "Penampilan natural sesuai latar cerita",
                    outfitLock = "Pakaian kasual rapi yang konsisten"
                )
            )
        }
        val locations = bible.locations.ifEmpty {
            listOf(
                LocationProfile(
                    locationName = "Lokasi Utama",
                    architectureAndPropsLock = "Tata ruang dan properti tetap konsisten"
                )
            )
        }

        return (startScene..endScene).map { number ->
            val index = number - 1
            val episodeNumber = blueprint.episodeOf(number)
            val outline = bible.episodeOutlines.firstOrNull { it.episodeNumber == episodeNumber }
            val location = locations[index % locations.size]
            val characterA = characters[index % characters.size]
            val characterB = if (characters.size > 1) characters[(index + 1) % characters.size] else null
            val present = if (characterB != null && number % 2 == 0) {
                listOf(characterA.name, characterB.name)
            } else {
                listOf(characterA.name)
            }
            val outfitSummary = present.joinToString(" | ") { name ->
                val profile = characters.firstOrNull { it.name == name } ?: characterA
                "${profile.name}: ${profile.outfitLock}"
            }
            val time = times[index % times.size]
            val shot = shots[index % shots.size]
            val beat = outline?.summary?.takeIf { it.isNotBlank() } ?: bible.synopsis

            Scene(
                sceneNumber = number,
                episodeNumber = episodeNumber,
                durationSeconds = 10,
                locationName = location.locationName,
                timeOfDay = time,
                cameraShot = shot,
                shotCategory = shot,
                charactersPresent = present,
                outfitState = outfitSummary,
                locationPropsState = location.architectureAndPropsLock,
                actionDescription = "${present.joinToString(" dan ")} beraktivitas di ${location.locationName} " +
                    "melanjutkan alur ($beat) dengan ekspresi dan gerak tubuh yang konsisten selama 10 detik.",
                hook = "Fokus pembuka adegan ke-$number pada gerak dan ekspresi ${present.first()}.",
                transition = if (number == startScene) "Opening Cut" else "Smooth Match Cut",
                extras = "Suasana lingkungan sekitar ${location.locationName} tetap wajar dan konsisten.",
                continuityNote = "Pertahankan busana ($outfitSummary), tata letak ${location.locationName}, dan waktu $time.",
                dialog = "[Dialog ${form.effectiveLanguage} — ${present.first()}]: \"Kita harus menjaga arah langkah kita bersama.\"",
                videoPrompt = "${form.characterStyle}, ${form.visualStyle}, $shot at ${location.locationName} during $time, " +
                    "${present.joinToString(" and ")} with locked outfits ($outfitSummary), " +
                    "consistent architecture (${location.architectureAndPropsLock}), smooth 10-second cinematic motion, " +
                    "no text, no subtitles."
            )
        }
    }
}
