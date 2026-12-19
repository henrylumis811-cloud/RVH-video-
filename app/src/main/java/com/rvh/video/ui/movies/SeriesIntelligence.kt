package com.rvh.video.ui.movies

import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.PlaybackHistoryEntity
import java.text.Normalizer

/**
 * Conservative local series detection. Only explicit season/episode markers are
 * considered; ordinary movie filenames are never guessed into a series.
 * Supports common scene, streaming-service, and manually named episode formats.
 */
data class SeriesEpisode(
    val video: LocalVideoEntity,
    val season: Int,
    val episode: Int,
    /** Human-readable title after the episode marker, when the filename provides one. */
    val episodeTitle: String,
    /** Explicit split-file part number; null means this is a single-file episode. */
    val partNumber: Int? = null,
    /** Last episode covered by this single physical file when an explicit multi-episode marker exists. */
    val episodeEnd: Int? = null,
    /** Number of equivalent local files detected for this identity, including the selected copy. */
    val equivalentCopyCount: Int = 1,
    /** Every physical URI represented by this logical episode, including non-selected duplicate copies. */
    val equivalentCopyUris: List<String> = emptyList(),
    /** Distinct non-empty episode titles found among equivalent local copies. */
    val conflictingTitles: List<String> = emptyList(),
    /** Alternative show identities implied by the containing folder, when it disagrees with the filename. */
    val conflictingSeriesTitles: List<String> = emptyList(),
) {
    /** Logical episode numbers represented by this file; playback still occurs only once. */
    val episodeNumbers: List<Int> get() = (episode..(episodeEnd ?: episode)).toList()
    /** All physical files that must receive the same library identity correction. */
    val identityCorrectionUris: List<String> get() =
        (equivalentCopyUris.ifEmpty { listOf(video.uri) } + video.uri).distinct()

    /**
     * Matches human titles and explicit local episode identifiers. All query terms must
     * match, allowing searches such as "pilot", "S01E02", "season 1 e2", or "part 2".
     */
    fun matchesEpisodeSearch(rawQuery: String): Boolean {
        var query = rawQuery.trim().lowercase().replace(Regex("\\s+"), " ")
        if (query.isEmpty()) return true
        val seasonPhrase = Regex("\\bseason\\s*(\\d{1,2})\\b").find(query)
        if (seasonPhrase != null) {
            if (seasonPhrase.groupValues[1].toIntOrNull() != season) return false
            query = query.replaceRange(seasonPhrase.range, " ").trim()
        }
        val episodePhrase = Regex("\\bepisode\\s*(\\d{1,3})\\b").find(query)
        if (episodePhrase != null) {
            val requestedEpisode = episodePhrase.groupValues[1].toIntOrNull()
            if (requestedEpisode !in episodeNumbers) return false
            query = query.replaceRange(episodePhrase.range, " ").trim()
        }
        if (query.isEmpty()) return true
        val paddedSeason = season.toString().padStart(2, '0')
        val paddedEpisode = episode.toString().padStart(2, '0')
        val end = episodeEnd ?: episode
        val searchable = buildString {
            append(episodeTitle.lowercase()).append(' ')
            append("season $season s$season s$paddedSeason ")
            append("episode $episode e$episode e$paddedEpisode s${paddedSeason}e$paddedEpisode ")
            append("$season x$episode ${season}x$paddedEpisode ")
            append("$episode $paddedEpisode ")
            if (end > episode) append("$episode-$end e$episode-e$end e$paddedEpisode-e${end.toString().padStart(2, '0')} ")
            partNumber?.let { append("part $it pt $it cd $it disc $it") }
        }
        return query.split(' ').filter(String::isNotBlank).all(searchable::contains)
    }
}

data class SeriesSeason(
    val number: Int,
    val episodes: List<SeriesEpisode>,
) {
    /**
     * Numbering gaps strictly between the lowest and highest episode present locally.
     * These are observations about this library, not proof that the show has no other
     * episodes before/after this range or that an entire season is complete.
     */
    val numberingGaps: List<Int> get() {
        val present = episodes.asSequence().flatMap { it.episodeNumbers.asSequence() }.filter { it > 0 }.toSet()
        val first = present.minOrNull() ?: return emptyList()
        val last = present.maxOrNull() ?: return emptyList()
        if (last - first <= 1) return emptyList()
        return (first + 1 until last).filterNot(present::contains)
    }

    /** Count of distinct episode numbers represented by local files. */
    val detectedEpisodeCount: Int get() = episodes.asSequence().flatMap { it.episodeNumbers.asSequence() }.distinct().count()

    /** Earliest unfinished episode in this season, preferring an episode already in progress. */
    fun nextPlaybackTarget(history: Map<String, PlaybackHistoryEntity>): SeriesPlaybackTarget? {
        val logicalEpisodes = episodes
            .flatMap { episode -> episode.episodeNumbers.map { it to episode } }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .values
        fun unfinishedCandidate(parts: List<SeriesEpisode>, inProgressOnly: Boolean): SeriesEpisode? =
            parts.firstOrNull { episode ->
                val entry = history[episode.video.uri]
                !isEpisodeCompleted(episode, entry) &&
                    (!inProgressOnly || episodeResumePosition(episode, entry) > 0L)
            }
        val target = logicalEpisodes.firstNotNullOfOrNull { unfinishedCandidate(it, true) }
            ?: logicalEpisodes.firstNotNullOfOrNull { unfinishedCandidate(it, false) }
            ?: return null
        return SeriesPlaybackTarget(
            episode = target,
            startPositionMs = episodeResumePosition(target, history[target.video.uri]),
            isReplay = false,
        )
    }

    /** Stable local representative for this season's artwork; never crosses season boundaries. */
    val artworkEpisode: SeriesEpisode? get() = episodes.maxWithOrNull(
        compareBy<SeriesEpisode> { if (it.partNumber == null) 1 else 0 }
            .thenBy { it.video.widthPx.toLong() * it.video.heightPx.toLong() }
            .thenBy { it.video.durationMs }
            .thenBy { -it.episode }
            .thenByDescending { it.video.uri }
    )

    /**
     * Detailed claims for episode numbers assigned to multiple distinct file spans.
     * Split parts sharing one span remain a single claim. Names are local filenames only;
     * no external guide is consulted and no file is automatically selected or removed.
     */
    val numberingConflicts: List<SeriesNumberingConflict> get() {
        val claims = episodes.flatMap { episode ->
            episode.episodeNumbers.map { number ->
                number to (episode.episode to (episode.episodeEnd ?: episode.episode)) to episode
            }
        }
        return claims.groupBy { it.first.first }
            .mapNotNull { (number, entries) ->
                val distinctSpans = entries.map { it.first.second }.distinct()
                if (distinctSpans.size < 2) return@mapNotNull null
                val descriptions = entries.distinctBy { it.second.video.uri }.map { entry ->
                    val episode = entry.second
                    val filename = episode.video.displayName.substringAfterLast('/')
                    val title = episode.episodeTitle.takeIf { it.isNotBlank() }
                    if (title == null) filename else "$title — $filename"
                }.sorted()
                SeriesNumberingConflict(number, descriptions)
            }.sortedBy { it.episodeNumber }
    }

    /** Compatibility view retained for existing UI and callers. */
    val overlappingEpisodeNumbers: List<Int> get() = numberingConflicts.map { it.episodeNumber }
}

data class SeriesNumberingConflict(
    val episodeNumber: Int,
    /** Distinct local file/title claims for this logical episode number. */
    val claims: List<String>,
)

/** Conservative relationship between two independently detected local series groups. */
enum class SeriesIdentityRelationship {
    /** Same normalized words, punctuation/case differences only. */
    NORMALIZED_VARIANT,
    /** Same title stem but different explicit years; likely distinct releases/remakes. */
    POSSIBLE_REMAKE,
    /** Very small spelling difference; requires human review and is never auto-merged. */
    POSSIBLE_TYPO,
}

data class SeriesIdentityCandidate(
    val firstTitle: String,
    val secondTitle: String,
    val relationship: SeriesIdentityRelationship,
)

data class SeriesPlaybackTarget(
    val episode: SeriesEpisode,
    val startPositionMs: Long,
    val isReplay: Boolean,
)

data class SeriesIdentityEvidence(
    /** Alternative folder-derived identity; it is evidence, not an automatic alias. */
    val alternativeTitle: String,
    /** Number of distinct episode files whose folders suggest this identity. */
    val affectedFileCount: Int,
    /** A few local filenames that demonstrate the disagreement. */
    val exampleFiles: List<String>,
)

data class SeriesGroup(
    val title: String,
    val episodes: List<SeriesEpisode>,
) {
    /**
     * Group-level summary of folder identity disagreements. Repeated evidence is
     * aggregated by normalized title, while distinct show groups remain separate.
     */
    val identityEvidence: List<SeriesIdentityEvidence> get() = episodes
        .flatMap { episode -> episode.conflictingSeriesTitles.map { it to episode } }
        .groupBy { canonicalIdentityKey(it.first) }
        .mapNotNull { (_, claims) ->
            val title = claims.map { it.first }.groupingBy { it }.eachCount()
                .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .firstOrNull()?.key ?: return@mapNotNull null
            val files = claims.map { it.second.video.displayName.substringAfterLast('/') }.distinct().sorted()
            SeriesIdentityEvidence(title, files.size, files.take(3))
        }
        .sortedWith(compareByDescending<SeriesIdentityEvidence> { it.affectedFileCount }.thenBy { it.alternativeTitle.lowercase() })

    private fun canonicalIdentityKey(value: String): String = Normalizer
        .normalize(Normalizer.normalize(value, Normalizer.Form.NFKC), Normalizer.Form.NFD)
        .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() ||
            Character.getType(it) == Character.COMBINING_SPACING_MARK.toInt() ||
            Character.getType(it) == Character.ENCLOSING_MARK.toInt() }
        .lowercase().filter(Char::isLetterOrDigit)

    /**
     * Stable representative source for the series thumbnail. Prefer a complete,
     * single-file episode over a split part, then the strongest available local
     * resolution. URI is the final tie-breaker so MediaStore scan order cannot
     * change the artwork source between refreshes.
     */
    val artworkEpisode: SeriesEpisode? get() = episodes.maxWithOrNull(
        compareBy<SeriesEpisode> { if (it.partNumber == null) 1 else 0 }
            .thenBy { it.video.widthPx.toLong() * it.video.heightPx.toLong() }
            .thenBy { it.video.durationMs }
            .thenBy { -it.season }
            .thenBy { -it.episode }
            .thenByDescending { it.video.uri }
    )

    val seasons: List<SeriesSeason> get() = episodes
        .groupBy { it.season }
        .map { (number, seasonEpisodes) -> SeriesSeason(number, seasonEpisodes) }
        .sortedBy { it.number }
    val seasonCount: Int get() = seasons.size
    /** Distinct season/episode pairs, so split files are not counted as extra episodes. */
    val detectedEpisodeCount: Int get() = episodes.asSequence()
        .flatMap { episode -> episode.episodeNumbers.asSequence().map { episode.season to it } }.distinct().count()
    val inProgressCount: Int get() = episodes.count {
        it.video.durationMs > 0L && it.video.resumePositionMs > 0L && it.video.resumePositionMs < it.video.durationMs
    }
    /** Selects the earliest unfinished episode, preferring an episode already in progress. */
    fun nextPlaybackTarget(history: Map<String, PlaybackHistoryEntity>): SeriesPlaybackTarget? {
        if (episodes.isEmpty()) return null
        val inProgress = episodes.firstOrNull { episode ->
            !isEpisodeCompleted(episode, history[episode.video.uri]) &&
                episodeResumePosition(episode, history[episode.video.uri]) > 0L
        }
        val nextUnwatched = inProgress ?: episodes.firstOrNull { episode ->
            !isEpisodeCompleted(episode, history[episode.video.uri])
        }
        val target = nextUnwatched ?: episodes.first()
        return SeriesPlaybackTarget(
            episode = target,
            startPositionMs = episodeResumePosition(target, history[target.video.uri]),
            isReplay = nextUnwatched == null,
        )
    }

    /** Queue the selected episode and later unfinished episodes, avoiding already-watched skips. */
    fun playbackQueueFrom(
        target: SeriesEpisode,
        history: Map<String, PlaybackHistoryEntity>,
        replayCompleted: Boolean = false,
    ): List<SeriesEpisode> {
        val startIndex = episodes.indexOfFirst { it.video.uri == target.video.uri }
        if (startIndex < 0) return emptyList()
        return episodes.drop(startIndex).filterIndexed { offset, episode ->
            offset == 0 || replayCompleted || !isEpisodeCompleted(episode, history[episode.video.uri])
        }
    }
}

/** Effective resume point across the library row and playback history. */
fun episodeResumePosition(
    episode: SeriesEpisode,
    history: PlaybackHistoryEntity?,
): Long = if (history?.completed == true) 0L else maxOf(
    episode.video.resumePositionMs,
    history?.lastPositionMs ?: 0L,
).coerceAtLeast(0L)

/** A near-finished saved position is treated as watched even if an end event was missed. */
fun isEpisodeCompleted(
    episode: SeriesEpisode,
    history: PlaybackHistoryEntity?,
): Boolean {
    if (history?.completed == true) return true
    val duration = episode.video.durationMs
    return duration > 0L && episodeResumePosition(episode, history) >= (duration * 0.95).toLong()
}

/** Stable status classification shared by series filters and their result counts.
 * A library-row resume point counts even when no history row has been persisted yet.
 */
fun episodeMatchesWatchStatus(
    episode: SeriesEpisode,
    history: PlaybackHistoryEntity?,
    status: String,
): Boolean {
    val completed = isEpisodeCompleted(episode, history)
    val resumePosition = episodeResumePosition(episode, history)
    return when (status.uppercase()) {
        "UNWATCHED" -> !completed && resumePosition <= 0L && (history == null || history.playCount <= 0)
        "IN PROGRESS" -> !completed && resumePosition > 0L
        "PLAYED BEFORE" -> !completed && resumePosition <= 0L && (history?.playCount ?: 0) > 0
        "WATCHED" -> completed
        else -> true
    }
}

object SeriesIntelligence {
    private val markers = listOf(
        // Files stored inside a show-named folder: S01E02.mkv / 1x02 - Pilot.mkv
        Regex("(?i)^()(?:S)(\\d{1,2})[ ._\\-]*(?:EPISODE|EP|E)[ ._\\-]*(\\d{1,3})(?:\\b|(?=E\\d)|[ ._\\-\\])])"),
        Regex("(?i)^()(?:Season)[ ._\\-]*(\\d{1,2})[ ._\\-]*(?:Episode|Ep)[ ._\\-]*(\\d{1,3})(?:\\b|[ ._\\-])"),
        Regex("(?i)^()(\\d{1,2})x(\\d{1,3})(?:\\b|(?=E\\d)|[ ._\\-\\])])"),
        // Show.S01E02, Show S1 EP02, Show - S01 - Episode 02
        Regex("(?i)^(.*?)[ ._\\-\\[(]+S(\\d{1,2})[ ._\\-]*(?:EPISODE|EP|E)[ ._\\-]*(\\d{1,3})(?:\\b|(?=E\\d)|[ ._\\-\\])])"),
        // Show 1x02, Show [1x02]
        Regex("(?i)^(.*?)[ ._\\-\\[(]+(\\d{1,2})x(\\d{1,3})(?:\\b|(?=E\\d)|[ ._\\-\\])])"),
        // Show Season 1 Episode 2 / Show Season 1 Ep 2
        Regex("(?i)^(.*?)\\s+Season\\s+(\\d{1,2})\\s+(?:Episode|Ep)\\s+(\\d{1,3})(?:\\b|[ ._\\-])"),
    )

    fun group(
        videos: List<LocalVideoEntity>,
        titleOverrides: Map<String, String> = emptyMap(),
    ): List<SeriesGroup> {
        val parsed = videos.mapNotNull(::parseEpisode).map { (detectedTitle, episode) ->
            (titleOverrides[episode.video.uri]?.trim()?.takeIf { it.isNotBlank() } ?: detectedTitle) to episode
        }
        return parsed.groupBy { canonicalSeriesKey(it.first) }
            .values.mapNotNull { entries ->
                // If multiple files represent the same episode, choose the strongest local
                // copy deterministically instead of whichever MediaStore row arrived first.
                val ordered = entries.map { it.second }
                    .groupBy { listOf(it.season, it.episode, it.episodeEnd ?: it.episode, it.partNumber ?: 0) }
                    .values
                    .map { variants ->
                        val selected = variants.maxWithOrNull(
                            compareBy<SeriesEpisode> { it.video.widthPx.toLong() * it.video.heightPx.toLong() }
                                .thenBy { it.video.durationMs }
                                .thenBy { it.video.dateModifiedEpochSeconds }
                                .thenByDescending { it.video.uri }
                        )!!
                        val titleVariants = variants.map { it.episodeTitle.trim() }
                            .filter(String::isNotBlank)
                            .distinctBy(::canonicalEpisodeTitle)
                            .sortedBy(String::lowercase)
                        val identityVariants = variants.flatMap { it.conflictingSeriesTitles }
                            .distinctBy(::canonicalSeriesKey)
                            .sortedBy(String::lowercase)
                        selected.copy(
                            equivalentCopyCount = variants.size,
                            equivalentCopyUris = variants.map { it.video.uri }.distinct().sorted(),
                            conflictingTitles = titleVariants.takeIf { it.size > 1 }.orEmpty(),
                            conflictingSeriesTitles = identityVariants,
                        )
                    }
                    .sortedWith(
                        compareBy<SeriesEpisode> { it.season }
                            .thenBy { it.episode }
                            .thenBy { it.episodeEnd ?: it.episode }
                            .thenBy { it.partNumber ?: 0 }
                            .thenBy { it.episodeTitle.lowercase() }
                            .thenBy { it.video.uri }
                    )

                // A season/episode-looking filename is only a candidate, not proof
                // of a series. Require at least two distinct episode numbers across
                // separate logical episode files after duplicate copies are collapsed.
                // Split parts of one episode do not qualify. A lone film named
                // "Title S01E01" therefore remains a standalone movie.
                val distinctEpisodeFiles = ordered.map { it.season to it.episode }.distinct().size
                ordered.takeIf { it.size >= 2 && distinctEpisodeFiles >= 2 }?.let {
                    val displayTitle = entries.groupingBy { cleanSeriesTitle(it.first) }
                        .eachCount()
                        .entries
                        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length }.thenBy { it.key })
                        .first().key
                    SeriesGroup(displayTitle, it)
                }
            }
            .sortedBy { it.title.lowercase() }
    }

    /**
     * Finds conservative name relationships between already separate groups. This is
     * advisory only: candidates never change grouping, overrides, files, or history.
     */
    fun findIdentityCandidates(groups: List<SeriesGroup>): List<SeriesIdentityCandidate> {
        val candidates = mutableListOf<SeriesIdentityCandidate>()
        for (leftIndex in groups.indices) {
            for (rightIndex in leftIndex + 1 until groups.size) {
                val left = groups[leftIndex].title
                val right = groups[rightIndex].title
                val leftKey = canonicalSeriesKey(left)
                val rightKey = canonicalSeriesKey(right)
                if (leftKey.isBlank() || rightKey.isBlank() || leftKey == rightKey) continue
                val leftYear = Regex("\\b(19|20)\\d{2}\\b").find(left)?.value
                val rightYear = Regex("\\b(19|20)\\d{2}\\b").find(right)?.value
                val leftStem = canonicalSeriesKey(left.replace(Regex("\\b(19|20)\\d{2}\\b"), " "))
                val rightStem = canonicalSeriesKey(right.replace(Regex("\\b(19|20)\\d{2}\\b"), " "))
                val relationship = when {
                    leftYear != null && rightYear != null && leftYear != rightYear && leftStem == rightStem && leftStem.isNotBlank() ->
                        SeriesIdentityRelationship.POSSIBLE_REMAKE
                    levenshteinDistance(leftKey, rightKey) == 1 && minOf(leftKey.length, rightKey.length) >= 6 ->
                        SeriesIdentityRelationship.POSSIBLE_TYPO
                    else -> continue
                }
                candidates += SeriesIdentityCandidate(left, right, relationship)
            }
        }
        return candidates.sortedWith(compareBy<SeriesIdentityCandidate> { it.relationship.ordinal }
            .thenBy { it.firstTitle.lowercase() }.thenBy { it.secondTitle.lowercase() })
    }

    private fun levenshteinDistance(first: String, second: String): Int {
        if (first == second) return 0
        if (first.isEmpty()) return second.length
        if (second.isEmpty()) return first.length
        var previous = IntArray(second.length + 1) { it }
        for (i in first.indices) {
            val current = IntArray(second.length + 1)
            current[0] = i + 1
            for (j in second.indices) {
                val substitution = previous[j] + if (first[i] == second[j]) 0 else 1
                current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, substitution)
            }
            previous = current
        }
        return previous[second.length]
    }

    fun parseEpisode(video: LocalVideoEntity): Pair<String, SeriesEpisode>? {
        val raw = video.displayName.substringAfterLast('/').substringBeforeLast('.', video.displayName)
        val match = markers.firstNotNullOfOrNull { it.find(raw) } ?: return null
        val detectedTitle = cleanSeriesTitle(match.groupValues[1])
        // Some libraries use a clean show folder and generic episode filenames
        // (for example: /Breaking Bad/S01E02.mkv). Use that folder only when it
        // is not a generic container name; never guess from a broad Movies/TV folder.
        val genericFolders = setOf("", "movies", "movie", "videos", "video", "tv", "series", "shows", "media", "downloads", "download", "season", "seasons")
        val seasonFolder = Regex("(?i)^season[ ._-]*\\d{1,2}$")
        val pathSegments = video.relativePath.split('/').map(::cleanSeriesTitle).filter(String::isNotBlank)
        // A path such as TV/Breaking Bad/Season 1 must resolve to Breaking Bad,
        // not to the generic Season 1 leaf. Ignore common library roots and
        // season-number directories, then use the nearest remaining ancestor.
        val pathFolderTitle = pathSegments.asReversed().firstOrNull { segment ->
            segment.lowercase() !in genericFolders && !seasonFolder.matches(segment)
        }
        val folderTitle = cleanSeriesTitle(video.folderName)
            .takeUnless { it.lowercase() in genericFolders || seasonFolder.matches(it) }
            ?: pathFolderTitle
        val title = detectedTitle.ifBlank { folderTitle.orEmpty() }
        val identityAlternatives = if (detectedTitle.isNotBlank() && !folderTitle.isNullOrBlank() &&
            canonicalSeriesKey(detectedTitle) != canonicalSeriesKey(folderTitle)) {
            listOf(folderTitle)
        } else emptyList()
        val season = match.groupValues[2].toIntOrNull() ?: return null
        val episode = match.groupValues[3].toIntOrNull() ?: return null
        if (title.isBlank() || season !in 0..99 || episode !in 1..999) return null

        val rawEpisodeTitle = raw.substring(match.range.last + 1)
            .trimStart(' ', '.', '_', '[', ']', '(', ')')
        // Explicit E markers are preferred. A numeric-only range is accepted
        // only when the season/episode marker itself consumed a trailing hyphen
        // (S01E01-02), and the number remains within the supported episode range.
        val explicitRangeMatch = Regex("(?i)^(?:[- ._]*)(?:E|EP|EPISODE)[ ._-]*(\\d{1,3})(?=$|[ ._\\-\\[])")
            .find(rawEpisodeTitle)
        val shortenedRangeMatch = if (explicitRangeMatch == null) {
            Regex("^-(\\d{1,3})(?=$|[ ._\\-\\[])").find(rawEpisodeTitle)
        } else null
        val rangeMatch = explicitRangeMatch ?: shortenedRangeMatch
        val rangeNumber = rangeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        val episodeEnd = rangeNumber?.takeIf { it in (episode + 1)..999 }
        val titleAfterRange = if (episodeEnd != null) {
            rawEpisodeTitle.removeRange(rangeMatch.range).trimStart(' ', '.', '_', '-', '[', ']', '(', ')')
        } else rawEpisodeTitle
        val releaseSuffix = Regex(
            "(?i)[ ._\\-\\[(]+(?:480p|576p|720p|1080p|1440p|2160p|4k|8k|x264|x265|h\\.?264|h\\.?265|hevc|avc|av1|web[-_. ]?dl|web[-_. ]?rip|blu[-_. ]?ray|brrip|hdrip|hdr|sdr|aac|ac3|eac3|dts|ddp(?:[ ._-]?5[ ._-]?1)?|proper|repack|10bit|8bit)(?:[ ._\\-\\[(].*)?$"
        )
        // Split-file markers are deliberately conservative. A suffix such as
        // "Part 1", "Pt. 2", "CD1" or "Disc 2" is explicit enough to retain
        // both files as parts of one logical episode instead of treating them as
        // duplicate quality variants and silently dropping one.
val partMatch = Regex("""(?i)(?:^|[ ._\-\[(]+)(?:part|pt\.?|cd|disc|disk)[ ._\-]*(\d{1,2})[ ._\])]*$""")
            .find(titleAfterRange)
        val partNumber = partMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 1..99 }
        val titleWithoutPart = if (partMatch != null) titleAfterRange.removeRange(partMatch.range).trim() else titleAfterRange
        val cleanedEpisodeTitle = titleWithoutPart
            .replace(releaseSuffix, "")
            .replace(Regex("[._]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', '_', '.', '[', ']', '(', ')')
            .takeIf { it.isNotBlank() }
            ?: "Episode ${episode.toString().padStart(2, '0')}"
        return title to SeriesEpisode(
            video, season, episode, cleanedEpisodeTitle, partNumber, episodeEnd,
            conflictingSeriesTitles = identityAlternatives,
        )
    }

    /**
     * Stable local identity for explicit series titles. Unicode compatibility forms,
     * accents, punctuation, and spacing are normalized so harmless metadata edits do
     * not split one show into multiple groups. The display title remains untouched.
     * Years and meaningful words are deliberately retained to avoid merging remakes.
     */
    private fun canonicalEpisodeTitle(title: String): String = Normalizer
        .normalize(title.lowercase(), Normalizer.Form.NFKD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        .filter(Char::isLetterOrDigit)

    /** True when two labels normalize to the same series identity key. */
    fun hasSameIdentity(firstTitle: String, secondTitle: String): Boolean {
        val first = canonicalSeriesKey(firstTitle)
        val second = canonicalSeriesKey(secondTitle)
        return first.isNotBlank() && first == second
    }

    private fun canonicalSeriesKey(title: String): String {
        val compatibility = Normalizer.normalize(cleanSeriesTitle(title), Normalizer.Form.NFKC)
        val decomposed = Normalizer.normalize(compatibility, Normalizer.Form.NFD)
        return decomposed
            .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() ||
                Character.getType(it) == Character.COMBINING_SPACING_MARK.toInt() ||
                Character.getType(it) == Character.ENCLOSING_MARK.toInt() }
            .lowercase()
            .filter(Char::isLetterOrDigit)
    }

    private fun cleanSeriesTitle(value: String): String = value
        .replace(Regex("[._]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim(' ', '-', '_', '.', '[', ']', '(', ')')
}
