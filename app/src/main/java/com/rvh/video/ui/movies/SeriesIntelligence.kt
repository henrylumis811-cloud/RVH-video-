package com.rvh.video.ui.movies

import com.rvh.video.data.model.LocalVideoEntity

/**
 * Conservative local series detection. Only explicit episode markers are
 * considered; ordinary movie filenames are never guessed into a series.
 * Supports Show.S01E02, Show 1x02 and Show Season 1 Episode 2 patterns.
 */
data class SeriesEpisode(
    val video: LocalVideoEntity,
    val season: Int,
    val episode: Int,
)

data class SeriesGroup(
    val title: String,
    val episodes: List<SeriesEpisode>,
) {
    val seasonCount: Int get() = episodes.map { it.season }.distinct().size
    val inProgressCount: Int get() = episodes.count {
        it.video.durationMs > 0L && it.video.resumePositionMs > 0L && it.video.resumePositionMs < it.video.durationMs
    }
    // Playback history currently resets completed items to position zero and
    // is not joined into this screen's entity stream. Therefore we deliberately
    // do not claim a watched count or infer the true next episode yet.
    val suggestedStartingEpisode: SeriesEpisode? get() = episodes.firstOrNull {
        it.video.resumePositionMs > 0L && it.video.durationMs > it.video.resumePositionMs
    } ?: episodes.firstOrNull()
}

object SeriesIntelligence {
    private val markers = listOf(
        Regex("(?i)^(.*?)[ ._\\-]+S(\\d{1,2})E(\\d{1,3})(?:\\b|[ ._\\-])"),
        Regex("(?i)^(.*?)[ ._\\-]+(\\d{1,2})x(\\d{1,3})(?:\\b|[ ._\\-])"),
        Regex("(?i)^(.*?)\\s+Season\\s+(\\d{1,2})\\s+Episode\\s+(\\d{1,3})(?:\\b|[ ._\\-])"),
    )

    fun group(videos: List<LocalVideoEntity>): List<SeriesGroup> {
        val episodes = videos.mapNotNull(::parseEpisode)
        return episodes.groupBy { it.first.lowercase().replace(Regex("\\s+"), " ").trim() }
            .values.mapNotNull { entries ->
                if (entries.size < 2) return@mapNotNull null
                val ordered = entries.map { it.second }
                    .distinctBy { it.season to it.episode }
                    .sortedWith(compareBy<SeriesEpisode> { it.season }.thenBy { it.episode })
                if (ordered.size < 2) null else SeriesGroup(entries.first().first, ordered)
            }
            .sortedBy { it.title.lowercase() }
    }

    fun parseEpisode(video: LocalVideoEntity): Pair<String, SeriesEpisode>? {
        val raw = video.displayName.substringAfterLast('/').substringBeforeLast('.', video.displayName)
        val match = markers.firstNotNullOfOrNull { it.find(raw) } ?: return null
        val title = match.groupValues[1].replace(Regex("[._-]+"), " ").trim()
        val season = match.groupValues[2].toIntOrNull() ?: return null
        val episode = match.groupValues[3].toIntOrNull() ?: return null
        if (title.isBlank() || season !in 0..99 || episode !in 1..999) return null
        return title to SeriesEpisode(video, season, episode)
    }
}
