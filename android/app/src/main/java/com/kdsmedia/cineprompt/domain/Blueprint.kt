package com.kdsmedia.cineprompt.domain

import kotlinx.serialization.Serializable

@Serializable
data class EpisodeSlot(
    val episodeNumber: Int,
    val durationMinutes: Int,
    val startScene: Int,
    val endScene: Int,
    val sceneCount: Int
)

@Serializable
data class Blueprint(
    val totalMinutes: Int,
    val totalScenes: Int,
    val episodeDurationMinutes: Int,
    val episodesCount: Int,
    val scenesPerEpisode: Int,
    val episodes: List<EpisodeSlot>
) {
    fun episodeOf(sceneNumber: Int): Int =
        episodes.firstOrNull { sceneNumber in it.startScene..it.endScene }?.episodeNumber
            ?: ((sceneNumber - 1) / scenesPerEpisode + 1).coerceAtMost(episodesCount)
}

object BlueprintCalculator {
    private data class Config(
        val episodeDurationMinutes: Int,
        val episodesCount: Int,
        val scenesPerEpisode: Int
    )

    private val mapping = mapOf(
        1 to Config(1, 1, 6),
        2 to Config(1, 2, 6),
        3 to Config(1, 3, 6),
        5 to Config(1, 5, 6),
        10 to Config(1, 10, 6),
        15 to Config(3, 5, 18),
        30 to Config(5, 6, 30),
        60 to Config(10, 6, 60),
        120 to Config(15, 8, 90)
    )

    fun forDuration(minutes: Int): Blueprint {
        val totalMinutes = minutes.coerceAtLeast(1)
        val totalScenes = totalMinutes * 6
        val config = mapping[totalMinutes]
            ?: Config(1, totalMinutes, 6)

        val episodes = (1..config.episodesCount).map { ep ->
            val start = (ep - 1) * config.scenesPerEpisode + 1
            val end = minOf(ep * config.scenesPerEpisode, totalScenes)
            EpisodeSlot(
                episodeNumber = ep,
                durationMinutes = config.episodeDurationMinutes,
                startScene = start,
                endScene = end,
                sceneCount = (end - start + 1).coerceAtLeast(0)
            )
        }

        return Blueprint(
            totalMinutes = totalMinutes,
            totalScenes = totalScenes,
            episodeDurationMinutes = config.episodeDurationMinutes,
            episodesCount = config.episodesCount,
            scenesPerEpisode = config.scenesPerEpisode,
            episodes = episodes
        )
    }
}
