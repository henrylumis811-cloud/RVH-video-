package com.rvh.video.data.local

import android.content.Context
import com.rvh.video.data.model.LocalVideoEntity
import java.security.MessageDigest

/**
 * Deliberately plain SharedPreferences rather than DataStore — with a
 * single boolean setting, DataStore's extra dependency and async-Flow
 * ceremony isn't worth it yet. Worth migrating if the settings list grows.
 */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Appearance mode: system, light, or dark. */
    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    /** Persisted URI pointing to the app-private copy of the selected wallpaper; null means bundled default. */
    var wallpaperUri: String?
        get() = prefs.getString(KEY_WALLPAPER_URI, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_WALLPAPER_URI) else putString(KEY_WALLPAPER_URI, value)
            }.apply()
        }

    /** Last Short the user reached, restored automatically when reopening Shorts. */
    var lastShortUri: String?
        get() = prefs.getString(KEY_LAST_SHORT_URI, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_LAST_SHORT_URI) else putString(KEY_LAST_SHORT_URI, value)
            }.apply()
        }

    /** Last playback position for [lastShortUri], saved locally for interruption recovery. */
    var lastShortPositionMs: Long
        get() = prefs.getLong(KEY_LAST_SHORT_POSITION_MS, 0L).coerceAtLeast(0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SHORT_POSITION_MS, value.coerceAtLeast(0L)).apply()

    /** Stable order of the active Shorts feed, persisted across process/device restarts. */
    var shortsFeedQueueUris: List<String>
        get() = runCatching {
            val raw = prefs.getString(KEY_SHORTS_FEED_QUEUE, null) ?: return@runCatching emptyList()
            val array = org.json.JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                }
            }.distinct()
        }.getOrDefault(emptyList())
        set(value) {
            val array = org.json.JSONArray()
            value.asSequence().filter(String::isNotBlank).distinct().forEach { array.put(it) }
            prefs.edit().putString(KEY_SHORTS_FEED_QUEUE, array.toString()).apply()
        }

    /** Shorts watched meaningfully are skipped on feed restore, but remain manually browsable. */
    var seenShortUris: Set<String>
        get() = prefs.getStringSet(KEY_SEEN_SHORT_URIS, emptySet())?.toSet() ?: emptySet()
        private set(value) = prefs.edit().putStringSet(KEY_SEEN_SHORT_URIS, value.toSet()).apply()

    fun markShortSeen(uri: String) {
        if (uri.isBlank()) return
        seenShortUris = seenShortUris + uri
    }

    /** Videos explicitly hidden from the Shorts feed; they remain in the library. */
    var hiddenShortUris: Set<String>
        get() = prefs.getStringSet(KEY_HIDDEN_SHORT_URIS, emptySet())?.toSet() ?: emptySet()
        private set(value) = prefs.edit().putStringSet(KEY_HIDDEN_SHORT_URIS, value.toSet()).apply()

    /** Source folders explicitly hidden from the Shorts feed; other library screens are unaffected. */
    var hiddenShortFolders: Set<String>
        get() = prefs.getStringSet(KEY_HIDDEN_SHORT_FOLDERS, emptySet())?.toSet() ?: emptySet()
        private set(value) = prefs.edit().putStringSet(KEY_HIDDEN_SHORT_FOLDERS, value.toSet()).apply()

    fun hideShort(uri: String) {
        if (uri.isBlank()) return
        hiddenShortUris = hiddenShortUris + uri
    }

    fun hideShortFolder(folderName: String) {
        if (folderName.isBlank()) return
        hiddenShortFolders = hiddenShortFolders + folderName
    }

    fun clearShortsFeedExclusions() {
        prefs.edit().remove(KEY_HIDDEN_SHORT_URIS).remove(KEY_HIDDEN_SHORT_FOLDERS).apply()
    }

    /** Whether the music queue should automatically advance when a track ends. */
    var autoAdvanceEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_ADVANCE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_ADVANCE, value).apply()

    /** Default speed used when opening a player for the first time. */
    var defaultPlaybackSpeed: Float
        get() = prefs.getFloat(KEY_DEFAULT_SPEED, 1.0f).coerceIn(0.5f, 2.0f)
        set(value) = prefs.edit().putFloat(KEY_DEFAULT_SPEED, value.coerceIn(0.5f, 2.0f)).apply()

    /** Preferred library ordering used by Movies and Music. */
    var librarySortMode: String
        get() = prefs.getString(KEY_LIBRARY_SORT, SORT_NEWEST) ?: SORT_NEWEST
        set(value) = prefs.edit().putString(KEY_LIBRARY_SORT, value).apply()

    var movieSortMode: String
        get() = prefs.getString(KEY_MOVIE_SORT, librarySortMode) ?: librarySortMode
        set(value) = prefs.edit().putString(KEY_MOVIE_SORT, value).apply()

    var musicSortMode: String
        get() = prefs.getString(KEY_MUSIC_SORT, librarySortMode) ?: librarySortMode
        set(value) = prefs.edit().putString(KEY_MUSIC_SORT, value).apply()

    /**
     * Most recent library searches, newest first. Kept small and local so the
     * search surface stays useful without turning into another database table.
     */
    var recentSearches: List<String>
        get() = runCatching {
            val raw = prefs.getString(KEY_RECENT_SEARCHES, null) ?: return@runCatching emptyList()
            val array = org.json.JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    array.optString(index).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            }.distinct().take(MAX_RECENT_SEARCHES)
        }.getOrDefault(emptyList())
        private set(value) {
            val array = org.json.JSONArray()
            value.distinct().take(MAX_RECENT_SEARCHES).forEach(array::put)
            prefs.edit().putString(KEY_RECENT_SEARCHES, array.toString()).apply()
        }

    fun rememberSearch(query: String) {
        val clean = query.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        recentSearches = buildList {
            add(clean)
            addAll(recentSearches.filterNot { it.equals(clean, ignoreCase = true) })
        }
    }

    fun clearRecentSearches() {
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply()
    }


    /** User-confirmed series names, keyed by each episode URI so corrections survive rescans. */
    var seriesTitleOverrides: Map<String, String>
        get() = runCatching {
            val raw = prefs.getString(KEY_SERIES_TITLE_OVERRIDES, null) ?: return@runCatching emptyMap()
            val json = org.json.JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val uri = keys.next()
                    val title = json.optString(uri).trim()
                    if (uri.isNotBlank() && title.isNotBlank()) put(uri, title)
                }
            }
        }.getOrDefault(emptyMap())
        set(value) {
            val json = org.json.JSONObject()
            value.filter { (uri, title) -> uri.isNotBlank() && title.isNotBlank() }
                .forEach { (uri, title) -> json.put(uri, title.trim()) }
            prefs.edit().putString(KEY_SERIES_TITLE_OVERRIDES, json.toString()).apply()
        }

    /**
     * Persist a user-confirmed title against both the current MediaStore URI and a
     * conservative file signature. The signature is only a recovery hint when a URI
     * changes; it is never used to rename media or alter playback records.
     */
    fun renameSeries(episodeUris: Collection<String>, title: String, videos: Collection<LocalVideoEntity> = emptyList()) {
        val cleanTitle = title.trim().replace(Regex("\\s+"), " ")
        if (episodeUris.isEmpty() || cleanTitle.isBlank()) return
        seriesTitleOverrides = seriesTitleOverrides + episodeUris.associateWith { cleanTitle }
        val byUri = videos.associateBy { it.uri }
        val uriSignatures = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES).toMutableMap()
        val signatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureLadders = readJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS).toMutableMap()
        // Keep the confirmed title per source URI as well as the legacy signature
        // fallback. Several physical copies can share one signature; a single
        // signature->title entry must not overwrite a different user's correction.
        episodeUris.forEach { uriSignatureTitles[it] = cleanTitle }
        episodeUris.mapNotNull(byUri::get).forEach { video ->
            val signatures = seriesRecoverySignatures(video)
            val signature = signatures.firstOrNull() ?: return@forEach
            uriSignatures[video.uri] = signature
            uriSignatureLadders[video.uri] = signatures
            signatureTitles.putIfAbsent(signature, cleanTitle)
        }
        writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES, uriSignatures)
        writeJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES, signatureTitles)
        writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES, uriSignatureTitles)
        writeJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS, uriSignatureLadders)
    }

    /**
     * Reattaches a saved correction after a MediaStore URI changes only when a
     * conservative signature identifies exactly one current local file. The newest
     * path-independent signature can survive a folder move; older path-bound signatures
     * remain supported for compatibility. Existing URI mappings always win.
     */
    fun resolveSeriesTitleOverrides(videos: Collection<LocalVideoEntity>): Map<String, String> {
        val resolved = seriesTitleOverrides.toMutableMap()
        // These maps are reconciled in-place below before the updated state is persisted.
        val uriSignatures = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES).toMutableMap()
        val signatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureLadders = readJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS).toMutableMap()
        val currentUris = videos.mapTo(mutableSetOf()) { it.uri }
        // Index the v5 metadata-drift-tolerant signature first, then v4 rename-tolerant,
        // v3 move-safe, path-bound v2, and legacy v1 signatures. V5 retains a normalized
        // filename plus a five-second duration bucket while ignoring mutable dimensions
        // and modification time. It can therefore survive routine metadata refreshes,
        // but not a simultaneous rename. Every signature still requires one unique
        // current candidate; ambiguous candidates are rejected.
        val candidates = videos.flatMap { video ->
            seriesRecoverySignatures(video).map { signature -> signature to video.uri }
        }.groupBy({ it.first }, { it.second })
        // Collect all viable historical claims before applying any of them. A single
        // stale record may look unique in isolation while another old record points
        // at the same current file with a different user-confirmed title. Applying
        // entries one-by-one made the winner depend on JSON/map iteration order.
        val proposals = uriSignatures.toList().mapNotNull { (oldUri, legacySignature) ->
            if (oldUri in currentUris) return@mapNotNull null
            val savedSignatures = uriSignatureLadders[oldUri].orEmpty().ifEmpty { listOf(legacySignature) }
            val target = selectSeriesIdentityRecoveryTarget(savedSignatures, candidates)
                ?: return@mapNotNull null
            val title = resolveSeriesIdentityProposalTitle(
                uriSignatureTitles[oldUri],
                signatureTitles[target.signature] ?: signatureTitles[legacySignature],
            ).orEmpty()
            if (title.isBlank()) return@mapNotNull null
            SeriesIdentityRecoveryProposal(target.currentUri, title, target.signature, oldUri)
        }
        var recoveredAny = false
        selectUnambiguousSeriesIdentityRecoveries(proposals).forEach { proposal ->
            val currentUri = proposal.currentUri
            // A correction already attached to the current URI is explicit and
            // must win over every stale recovery hint.
            if (currentUri in resolved) return@forEach
            resolved[currentUri] = proposal.title
            // Promote the chosen strongest signature and its URI-specific title so
            // later rescans no longer depend on a shared signature->title fallback.
            // Retire only historical records that independently resolved to this
            // exact target and exact title. Never erase another duplicate copy's
            // correction merely because it shares a weaker signature.
            proposals.asSequence()
                .filter { it.currentUri == currentUri && it.title == proposal.title }
                .map { it.historicalUri }
                .filter(String::isNotBlank)
                .distinct()
                .forEach { staleUri ->
                    uriSignatures.remove(staleUri)
                    uriSignatureTitles.remove(staleUri)
                    uriSignatureLadders.remove(staleUri)
                }
            uriSignatures[currentUri] = proposal.signature
            uriSignatureTitles[currentUri] = proposal.title
            videos.firstOrNull { it.uri == currentUri }?.let { currentVideo ->
                uriSignatureLadders[currentUri] = seriesRecoverySignatures(currentVideo)
            }
            recoveredAny = true
        }
        if (recoveredAny) {
            // A legacy signature title must not outlive every URI record that
            // references it: a later unrelated file could otherwise inherit it.
            signatureTitles.keys.toList().forEach { signature ->
                if (!isSeriesIdentitySignatureReferenced(signature, uriSignatures, uriSignatureLadders)) {
                    signatureTitles.remove(signature)
                }
            }
            writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES, uriSignatures)
            writeJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES, signatureTitles)
            writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES, uriSignatureTitles)
            writeJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS, uriSignatureLadders)
        }
        return resolved
    }

    fun clearSeriesNameOverride(episodeUris: Collection<String>) {
        if (episodeUris.isEmpty()) return
        val remaining = seriesTitleOverrides - episodeUris.toSet()
        seriesTitleOverrides = remaining
        val uriSignatures = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES).toMutableMap()
        val signatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureTitles = readJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES).toMutableMap()
        val uriSignatureLadders = readJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS).toMutableMap()
        episodeUris.forEach(uriSignatureTitles::remove)
        episodeUris.forEach(uriSignatureLadders::remove)
        episodeUris.forEach(uriSignatures::remove)
        // Check every saved fallback signature, not only each URI's primary key.
        signatureTitles.keys.toList().forEach { signature ->
            if (!isSeriesIdentitySignatureReferenced(signature, uriSignatures, uriSignatureLadders)) {
                signatureTitles.remove(signature)
            }
        }
        writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURES, uriSignatures)
        writeJsonStringMap(KEY_SERIES_IDENTITY_SIGNATURE_TITLES, signatureTitles)
        writeJsonStringMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES, uriSignatureTitles)
        writeJsonStringListMap(KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS, uriSignatureLadders)
    }

    private fun seriesRecoverySignatures(video: LocalVideoEntity): List<String> {
        val name = video.displayName.substringAfterLast('/').trim().lowercase()
        if (name.isBlank() || video.durationMs <= 0L) return emptyList()
        val folder = video.relativePath.trimEnd('/').lowercase().ifBlank { video.folderName.trim().lowercase() }
        val legacyRaw = "$folder|$name|${video.durationMs}"
        val versionedRaw = "v2|$folder|$name|${video.durationMs}|${video.dateModifiedEpochSeconds}"
        // Folder-independent identity hint: moving a file changes its path but normally
        // preserves its name, duration, dimensions, and MediaStore modification time.
        val moveSafeRaw = "v3|$name|${video.durationMs}|${video.widthPx}x${video.heightPx}|${video.dateModifiedEpochSeconds}"
        // Rename-tolerant hint: filename and folder are excluded. This is deliberately
        // weaker, so resolveSeriesTitleOverrides accepts it only for one unique current
        // candidate. Metadata collisions remain unresolved rather than guessed.
        val renameSafeRaw = "v4|${video.durationMs}|${video.widthPx}x${video.heightPx}|${video.dateModifiedEpochSeconds}"
        // V5 tolerates dimension and timestamp drift. Keep the normalized filename
        // as an identity anchor and round duration to five-second buckets to absorb
        // small container/metadata reporting differences without broad fuzzy matching.
        val stableName = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFKC)
            .lowercase()
            .replace(Regex("\\.[a-z0-9]{2,5}$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val durationBucket = ((video.durationMs + 2_500L) / 5_000L) * 5_000L
        val metadataDriftRaw = "v5|$stableName|$durationBucket"
        fun digest(raw: String): String = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        // Put v5 first for metadata refreshes; v4 remains the stronger route for
        // move+rename recovery when dimensions and modification time are unchanged.
        return listOf("v5:${digest(metadataDriftRaw)}", "v4:${digest(renameSafeRaw)}", "v3:${digest(moveSafeRaw)}", "v2:${digest(versionedRaw)}", digest(legacyRaw))
    }

    private fun readJsonStringMap(key: String): Map<String, String> = runCatching {
        val json = org.json.JSONObject(prefs.getString(key, null) ?: return@runCatching emptyMap())
        buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val item = keys.next()
                json.optString(item).takeIf(String::isNotBlank)?.let { put(item, it) }
            }
        }
    }.getOrDefault(emptyMap())

    private fun readJsonStringListMap(key: String): Map<String, List<String>> = runCatching {
        val json = org.json.JSONObject(prefs.getString(key, null) ?: return@runCatching emptyMap())
        buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val item = keys.next()
                val array = json.optJSONArray(item) ?: continue
                val values = buildList {
                    for (index in 0 until array.length()) {
                        array.optString(index).takeIf(String::isNotBlank)?.let(::add)
                    }
                }.distinct()
                if (item.isNotBlank() && values.isNotEmpty()) put(item, values)
            }
        }
    }.getOrDefault(emptyMap())

    private fun writeJsonStringListMap(key: String, values: Map<String, List<String>>) {
        val json = org.json.JSONObject()
        values.forEach { (item, entries) ->
            if (item.isNotBlank() && entries.isNotEmpty()) {
                json.put(item, org.json.JSONArray(entries.distinct()))
            }
        }
        prefs.edit().putString(key, json.toString()).apply()
    }

    private fun writeJsonStringMap(key: String, values: Map<String, String>) {
        val json = org.json.JSONObject()
        values.forEach { (item, value) -> if (item.isNotBlank() && value.isNotBlank()) json.put(item, value) }
        prefs.edit().putString(key, json.toString()).apply()
    }

    /** Music queue playback mode: sequential, shuffle, or repeat-one. */
    var musicQueueMode: String
        get() = prefs.getString(KEY_MUSIC_QUEUE_MODE, MUSIC_QUEUE_SEQUENTIAL) ?: MUSIC_QUEUE_SEQUENTIAL
        set(value) = prefs.edit().putString(KEY_MUSIC_QUEUE_MODE, value).apply()

    /** Preferred movie grid density. */
    var movieGridColumns: Int
        get() = prefs.getInt(KEY_GRID_COLUMNS, 3).coerceIn(2, 4)
        set(value) = prefs.edit().putInt(KEY_GRID_COLUMNS, value.coerceIn(2, 4)).apply()

    /** Preferred Movies library presentation: grid or list. */
    var movieDisplayMode: String
        get() = prefs.getString(KEY_MOVIE_DISPLAY_MODE, DISPLAY_GRID) ?: DISPLAY_GRID
        set(value) = prefs.edit().putString(KEY_MOVIE_DISPLAY_MODE, value).apply()

    /** Preferred Music library presentation: list or grid. */
    var musicDisplayMode: String
        get() = prefs.getString(KEY_MUSIC_DISPLAY_MODE, DISPLAY_LIST) ?: DISPLAY_LIST
        set(value) = prefs.edit().putString(KEY_MUSIC_DISPLAY_MODE, value).apply()

    /** Mirrors the "Auto floating play" toggle — gates whether Music Videos arms auto-enter PiP on playback. */
    var autoFloatingPlayEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_FLOATING_PLAY, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_FLOATING_PLAY, value).apply()

    companion object {
        private const val PREFS_NAME = "rvh_settings"
        private const val KEY_AUTO_FLOATING_PLAY = "auto_floating_play"
        private const val KEY_LAST_SHORT_URI = "last_short_uri"
        private const val KEY_LAST_SHORT_POSITION_MS = "last_short_position_ms"
        private const val KEY_SHORTS_FEED_QUEUE = "shorts_feed_queue_uris"
        private const val KEY_SEEN_SHORT_URIS = "seen_short_uris"
        private const val KEY_HIDDEN_SHORT_URIS = "shorts_hidden_uris"
        private const val KEY_HIDDEN_SHORT_FOLDERS = "shorts_hidden_folders"
        private const val KEY_WALLPAPER_URI = "app_wallpaper_uri"
        private const val KEY_MUSIC_QUEUE_MODE = "music_queue_mode"
        private const val KEY_AUTO_ADVANCE = "auto_advance"
        private const val KEY_DEFAULT_SPEED = "default_playback_speed"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LIBRARY_SORT = "library_sort"
        private const val KEY_MOVIE_SORT = "movie_sort"
        private const val KEY_MUSIC_SORT = "music_sort"
        private const val KEY_GRID_COLUMNS = "movie_grid_columns"
        private const val KEY_MOVIE_DISPLAY_MODE = "movie_display_mode"
        private const val KEY_MUSIC_DISPLAY_MODE = "music_display_mode"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
        private const val KEY_SERIES_TITLE_OVERRIDES = "series_title_overrides"
        private const val KEY_SERIES_IDENTITY_URI_SIGNATURES = "series_identity_uri_signatures"
        private const val KEY_SERIES_IDENTITY_SIGNATURE_TITLES = "series_identity_signature_titles"
        private const val KEY_SERIES_IDENTITY_URI_SIGNATURE_TITLES = "series_identity_uri_signature_titles"
        private const val KEY_SERIES_IDENTITY_URI_SIGNATURE_LADDERS = "series_identity_uri_signature_ladders"
        private const val MAX_RECENT_SEARCHES = 8
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        const val SORT_NEWEST = "newest"
        const val SORT_OLDEST = "oldest"
        const val SORT_NAME = "name"
        const val SORT_LONGEST = "longest"
        const val DISPLAY_GRID = "grid"
        const val DISPLAY_LIST = "list"
        const val MUSIC_QUEUE_SEQUENTIAL = "sequential"
        const val MUSIC_QUEUE_SHUFFLE = "shuffle"
        const val MUSIC_QUEUE_REPEAT_ONE = "repeat_one"
    }
}
