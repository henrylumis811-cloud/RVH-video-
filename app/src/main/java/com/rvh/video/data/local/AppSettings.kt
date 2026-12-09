package com.rvh.video.data.local

import android.content.Context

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
