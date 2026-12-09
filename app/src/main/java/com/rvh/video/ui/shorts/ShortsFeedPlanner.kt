package com.rvh.video.ui.shorts

import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.PlaybackHistoryEntity
import kotlin.random.Random

/**
 * Builds a fresh Shorts session without changing the user's library order.
 * Ranking is session-local and deliberately uses only metadata already in the
 * local library and playback history; it never uploads viewing behaviour.
 */
object ShortsFeedPlanner {

    fun build(
        shorts: List<LocalVideoEntity>,
        history: List<PlaybackHistoryEntity>,
        seed: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        excludedUris: Set<String> = emptySet(),
        excludedFolders: Set<String> = emptySet(),
    ): List<LocalVideoEntity> {
        // Feed preferences are applied only to Shorts. The underlying library
        // remains unchanged, and exclusions are exact URI/folder matches.
        val uniqueShorts = shorts
            .asSequence()
            .filterNot { it.uri in excludedUris }
            .filterNot { it.folderName in excludedFolders }
            .distinctBy { it.uri }
            .toList()
        if (uniqueShorts.size < 2) return uniqueShorts

        val historyByUri = history.associateBy { it.videoUri }
        val random = Random(seed)
        val newestModified = uniqueShorts.maxOf { it.dateModifiedEpochSeconds }
        val oldestModified = uniqueShorts.minOf { it.dateModifiedEpochSeconds }
        val modifiedRange = (newestModified - oldestModified).coerceAtLeast(1L)
        val remaining = uniqueShorts.toMutableList()
        val result = ArrayList<LocalVideoEntity>(uniqueShorts.size)
        val recentFolders = ArrayDeque<String>()
        var previousPortrait = false
        var previousDurationBucket: Long? = null

        while (remaining.isNotEmpty()) {
            val selected = remaining.maxBy { video ->
                val entry = historyByUri[video.uri]
                var score = random.nextDouble(0.0, 6.0)

                if (entry == null) {
                    score += 36.0
                } else {
                    val ageHours = ((nowEpochMs - entry.lastPlayedEpochMs) / 3_600_000.0)
                        .coerceAtLeast(0.0)
                    // A 24-hour cooldown fades gradually instead of permanently
                    // burying videos the user has already watched.
                    score -= (24.0 - ageHours).coerceAtLeast(0.0) * 1.25
                    score -= entry.playCount.coerceIn(0, 8) * 2.0
                    if (entry.completed) score -= 3.0
                }

                // Rotate sources: penalize folders used in the last two positions.
                if (video.folderName in recentFolders) score -= 24.0

                // Alternate portrait and landscape-ish clips when possible.
                val portrait = video.heightPx > video.widthPx
                if (result.isNotEmpty() && portrait == previousPortrait) score -= 4.0

                // Avoid several similarly short/long clips appearing together.
                val durationBucket = (video.durationMs / 15_000L).coerceAtLeast(0L)
                if (previousDurationBucket != null && durationBucket == previousDurationBucket) {
                    score -= 2.5
                }

                // Small recency preference; diversity and watch history dominate.
                val recency = (video.dateModifiedEpochSeconds - oldestModified).toDouble() / modifiedRange
                score += recency * 5.0
                score
            }

            result += selected
            remaining.remove(selected)
            previousPortrait = selected.heightPx > selected.widthPx
            previousDurationBucket = (selected.durationMs / 15_000L).coerceAtLeast(0L)
            recentFolders.addLast(selected.folderName)
            while (recentFolders.size > 2) recentFolders.removeFirst()
        }

        return result
    }
}
