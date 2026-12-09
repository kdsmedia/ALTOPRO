package com.kdsmedia.cineprompt.domain

import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.Scene

object ScriptFormatter {

    fun sceneText(scene: Scene, dialogueLanguage: String): String {
        val number = scene.sceneNumber.toString().padStart(3, '0')
        return buildString {
            appendLine("[SCENE $number | EPISODE ${scene.episodeNumber} | DURASI: 10 DETIK]")
            appendLine("Lokasi: ${scene.locationName} (${scene.timeOfDay}) | Kamera: ${scene.cameraShot}")
            appendLine("Kunci Busana: ${scene.outfitState}")
            appendLine("Kunci Lokasi & Properti: ${scene.locationPropsState}")
            appendLine("Aksi: ${scene.actionDescription}")
            appendLine("Hook: ${scene.hook}")
            appendLine("Transisi: ${scene.transition}")
            appendLine("Figuran & Lingkungan: ${scene.extras}")
            appendLine("Kategori Shot: ${scene.shotCategory.ifBlank { scene.cameraShot }}")
            appendLine("Kesinambungan: ${scene.continuityNote}")
            appendLine("Dialog ($dialogueLanguage): \"${scene.dialog}\"")
            append("Prompt Video AI: ${scene.videoPrompt}")
        }
    }

    fun episodeText(project: Project, episodeNumber: Int): String {
        val episode = project.blueprint.episodes.firstOrNull { it.episodeNumber == episodeNumber }
            ?: return ""
        val scenes = project.scenes.filter { it.sceneNumber in episode.startScene..episode.endScene }
        return buildString {
            appendLine(
                "=== ${project.title.uppercase()} — EPISODE ${episode.episodeNumber} " +
                    "(Scene ${episode.startScene.toString().padStart(3, '0')}–${episode.endScene.toString().padStart(3, '0')}) ==="
            )
            appendLine()
            append(scenes.joinToString("\n\n----------------------------------------\n\n") {
                sceneText(it, project.dialogueLanguage)
            })
        }
    }

    fun fullScript(project: Project): String = buildString {
        appendLine("JUDUL FILM: ${project.title}")
        appendLine("SINOPSIS: ${project.synopsis}")
        appendLine(
            "DURASI: ${project.blueprint.totalMinutes} Menit " +
                "(${project.blueprint.episodesCount} Episode, ${project.scenes.size} Scene @ 10 Detik)"
        )
        appendLine("NEGARA LATAR: ${project.country} | BAHASA DIALOG: ${project.dialogueLanguage}")
        appendLine("STYLE VISUAL: ${project.characterStyle} | SINEMATOGRAFI: ${project.visualStyle}")
        appendLine()
        appendLine("=== KUNCI KARAKTER & BUSANA TETAP ===")
        project.characters.forEach { appendLine("- ${it.name}: ${it.appearance} | Busana: ${it.outfitLock}") }
        appendLine()
        appendLine("=== KUNCI ARSITEKTUR LOKASI & PROPERTI ===")
        project.locations.forEach { appendLine("- ${it.locationName}: ${it.architectureAndPropsLock}") }
        appendLine()
        project.blueprint.episodes.forEach { episode ->
            val outline = project.episodeOutlines.firstOrNull { it.episodeNumber == episode.episodeNumber }
            appendLine("============================================================")
            appendLine(
                "EPISODE ${episode.episodeNumber}" +
                    (outline?.let { ": ${it.episodeTitle}" } ?: "") +
                    " (Scene ${episode.startScene.toString().padStart(3, '0')}–${episode.endScene.toString().padStart(3, '0')})"
            )
            appendLine("============================================================")
            project.scenes
                .filter { it.sceneNumber in episode.startScene..episode.endScene }
                .forEach { scene ->
                    appendLine()
                    appendLine(sceneText(scene, project.dialogueLanguage))
                }
            appendLine()
        }
    }
}
