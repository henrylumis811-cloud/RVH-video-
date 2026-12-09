package com.rvh.video.player

import android.content.Context
import android.media.audiofx.Equalizer
import com.rvh.video.data.local.AppSettings
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Consumer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single point of ExoPlayer lifecycle management for app-level playback.
 *
 * The manager deliberately exposes a small immutable state surface so UI can
 * observe the player without maintaining a second, easily-diverging state
 * machine. It also remembers the last media URI/position across process death.
 */
/**
 * Applies a signed timing adjustment to parsed subtitle cue windows. The parser
 * delegates format handling to Media3, so SRT/VTT/TTML/ASS keep their native
 * parsing and styling semantics. Positive values delay captions; negative
 * values bring them forward.
 */
@UnstableApi
private class OffsetSubtitleParserFactory(
    private val offsetForUri: (String) -> Long,
    private val currentUri: () -> String?,
) : SubtitleParser.Factory {
    private val delegate = DefaultSubtitleParserFactory()

    override fun supportsFormat(format: Format): Boolean = delegate.supportsFormat(format)

    override fun getCueReplacementBehavior(format: Format): Int = delegate.getCueReplacementBehavior(format)

    override fun create(format: Format): SubtitleParser {
        val parser = delegate.create(format)
        val offsetUs = (currentUri()?.let(offsetForUri) ?: 0L) * 1_000L
        if (offsetUs == 0L) return parser
        return object : SubtitleParser {
            override fun getCueReplacementBehavior(): Int = parser.getCueReplacementBehavior()

            override fun parse(
                data: ByteArray,
                offset: Int,
                length: Int,
                outputOptions: SubtitleParser.OutputOptions,
                output: Consumer<CuesWithTiming>,
            ) {
                val adjustedOptions = if (outputOptions.outputAllCues || outputOptions.startTimeUs == C.TIME_UNSET) {
                    SubtitleParser.OutputOptions.allCues()
                } else {
                    SubtitleParser.OutputOptions.onlyCuesAfter(outputOptions.startTimeUs - offsetUs)
                }
                parser.parse(data, offset, length, adjustedOptions) { cues ->
                    val start = if (cues.startTimeUs == C.TIME_UNSET) C.TIME_UNSET else cues.startTimeUs + offsetUs
                    output.accept(CuesWithTiming(cues.cues.toList(), start, cues.durationUs))
                }
            }

            override fun reset() = parser.reset()
        }
    }
}

class PlayerManager(context: Context) {

    private val appContext = context.applicationContext
    private val sessionStore = PlaybackSessionStore(appContext)
    // The manager is application-scoped. Keep its coroutine scope alive across
    // decoder release/recreation; release() only tears down the player resources.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var lastPersistedPositionMs = -1L
    private var lastPersistedUri: String? = null
    private var player: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private val audioPrefs = appContext.getSharedPreferences("rvh_audio_preferences", Context.MODE_PRIVATE)
    private val subtitlePrefs = appContext.getSharedPreferences("rvh_external_subtitles", Context.MODE_PRIVATE)
    private var clearingPlayback = false
    private var queueUris: List<String> = emptyList()
    private var queueIndex: Int = -1
    private var queueShuffle = false
    private var queueRepeatOne = false
    private var queueAutoAdvance = true
    private var queueRestored = false
    private var trackPreferencesAppliedUri: String? = null
    private val listeners = LinkedHashSet<Player.Listener>()

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val internalListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publish()
            if (!isPlaying && !clearingPlayback) persist(force = true)
        }
        override fun onTracksChanged(tracks: Tracks) {
            val uri = currentUri() ?: return
            if (trackPreferencesAppliedUri != uri) {
                trackPreferencesAppliedUri = uri
                applySavedTrackPreferences(uri, tracks)
            } else {
                persistSelectedTrackPreferences(uri, tracks)
            }
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            publish()
            if (playbackState == Player.STATE_ENDED && !clearingPlayback && queueAutoAdvance && AppSettings(appContext).autoAdvanceEnabled) {
                advanceQueue()
            }
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // A previous item's failure must not remain attached to the newly
            // selected item. Media3 may emit the transition before the new
            // source has finished preparing, so clear the UI error immediately.
            _state.value = _state.value.copy(errorMessage = null)
            publish()
            if (!clearingPlayback) persist(force = true)
        }
        override fun onPositionDiscontinuity(reason: Int) {
            publish()
            if (!clearingPlayback && reason == Player.DISCONTINUITY_REASON_SEEK) persist(force = true)
        }
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = publish()
        override fun onPlayerError(error: PlaybackException) {
            // Keep the error actionable without exposing a potentially noisy
            // decoder/source exception string directly to the player UI.
            _state.value = _state.value.copy(
                errorMessage = friendlyPlaybackError(error)
            )
            publish()
            if (!clearingPlayback) persist(force = true)
        }
    }

    @OptIn(UnstableApi::class)
    fun getOrCreate(): ExoPlayer {
        restoreQueueIfNeeded()
        return player ?: ExoPlayer.Builder(appContext)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(appContext).setSubtitleParserFactory(
                OffsetSubtitleParserFactory(
                    { uri -> subtitlePrefs.getLong(subtitleKey(uri, "offset_ms"), 0L) },
                    ::currentUri,
                ),
            )
        )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setLoadControl(
            DefaultLoadControl.Builder()
                // Keep enough data buffered for smooth playback without retaining
                // a large decoded/buffered window on memory-constrained phones.
                .setBufferDurationsMs(
                    8_000,
                    45_000,
                    1_500,
                    3_000,
                )
                .setBackBuffer(5_000, false)
                .build()
        )
        .build()
        .also { created ->
            // Restore the last selected speed as soon as the service recreates
            // its player. This covers app-driven playback as well as Android
            // media-button/background resumption, without waiting for a screen
            // to be composed and reapply the same setting.
            created.setPlaybackParameters(PlaybackParameters(sessionStore.read().playbackSpeed))
            created.addListener(internalListener)
            listeners.forEach(created::addListener)
            player = created
            attachEqualizer(created.audioSessionId)
            startTicker()
            publish()
        }
    }

    fun play(uri: String, startPositionMs: Long = 0L) {
        clearQueueState()
        trackPreferencesAppliedUri = null
        val exoPlayer = getOrCreate()
        persist(force = true)
        val positionMs = startPositionMs.coerceAtLeast(0L)
        _state.value = _state.value.copy(uri = uri, errorMessage = null)
        exoPlayer.setMediaItem(mediaItemWithSavedSubtitle(uri), positionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        publish()
        persist(force = true)
    }


    fun setQueue(
        uris: List<String>,
        startIndex: Int,
        startPositionMs: Long,
        shuffle: Boolean,
        repeatOne: Boolean,
        autoAdvance: Boolean,
    ) {
        val normalized = uris.filter { it.isNotBlank() }.distinct()
        if (normalized.isEmpty()) return
        queueUris = normalized
        queueIndex = startIndex.coerceIn(0, normalized.lastIndex)
        queueShuffle = shuffle
        queueRepeatOne = repeatOne
        queueAutoAdvance = autoAdvance
        queueRestored = true
        persistQueue()
        playQueueIndex(startPositionMs)
    }

    /** Attach a user-selected sidecar subtitle to the currently playing item without
     * rebuilding or discarding the surrounding queue. */
    fun addExternalSubtitle(uri: String, mimeType: String, label: String): Boolean {
        val exoPlayer = player ?: return false
        val current = exoPlayer.currentMediaItem ?: return false
        val index = exoPlayer.currentMediaItemIndex
        if (index == C.INDEX_UNSET || index !in 0 until exoPlayer.mediaItemCount) return false
        val mediaUri = current.localConfiguration?.uri?.toString() ?: return false
        subtitlePrefs.edit()
            .putString(subtitleKey(mediaUri, "uri"), uri)
            .putString(subtitleKey(mediaUri, "mime"), mimeType)
            .putString(subtitleKey(mediaUri, "label"), label)
            .apply()
        val updated = mediaItemWithSavedSubtitle(mediaUri, current)
        exoPlayer.replaceMediaItem(index, updated)
        return true
    }

    /** Persist a per-media subtitle timing offset and reload the current item at its exact position. */
    fun setSubtitleOffset(offsetMs: Long): Boolean {
        val exoPlayer = player ?: return false
        val index = exoPlayer.currentMediaItemIndex
        if (index == C.INDEX_UNSET || index !in 0 until exoPlayer.mediaItemCount) return false
        val uri = currentUri() ?: return false
        val currentItem = exoPlayer.currentMediaItem ?: return false
        val bounded = offsetMs.coerceIn(-5_000L, 5_000L)
        subtitlePrefs.edit().putLong(subtitleKey(uri, "offset_ms"), bounded).apply()
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exoPlayer.playWhenReady
        exoPlayer.replaceMediaItem(index, mediaItemWithSavedSubtitle(uri, currentItem))
        exoPlayer.seekTo(index, position)
        exoPlayer.playWhenReady = wasPlaying
        return true
    }

    private fun subtitleKey(mediaUri: String, field: String) = "${mediaUri.hashCode()}_$field"

    private fun mediaItemWithSavedSubtitle(uri: String, base: MediaItem = MediaItem.fromUri(uri)): MediaItem {
        val sidecarUri = subtitlePrefs.getString(subtitleKey(uri, "uri"), null) ?: return base
        val mime = subtitlePrefs.getString(subtitleKey(uri, "mime"), null) ?: return base
        val label = subtitlePrefs.getString(subtitleKey(uri, "label"), "External subtitle") ?: "External subtitle"
        val config = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(sidecarUri))
            .setMimeType(mime)
            .setLanguage("und")
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        return base.buildUpon().setSubtitleConfigurations(listOf(config)).build()
    }

    fun setQueueMode(shuffle: Boolean, repeatOne: Boolean, autoAdvance: Boolean) {
        queueShuffle = shuffle
        queueRepeatOne = repeatOne
        queueAutoAdvance = autoAdvance
        queueRestored = true
        persistQueue()
    }

    fun nextQueueItem(): Boolean {
        if (queueUris.isEmpty()) return false
        queueIndex = nextIndex() ?: return false
        persistQueue()
        playQueueIndex(0L)
        return true
    }

    fun previousQueueItem(): Boolean {
        if (queueUris.isEmpty()) return false
        val previous = if (queueIndex > 0) queueIndex - 1 else return false
        queueIndex = previous
        persistQueue()
        playQueueIndex(0L)
        return true
    }

    private fun advanceQueue() {
        if (queueUris.isEmpty()) return
        if (queueRepeatOne) {
            persistQueue()
            playQueueIndex(0L)
            return
        }
        val next = nextIndex() ?: run {
            queueAutoAdvance = false
            persistQueue()
            return
        }
        queueIndex = next
        persistQueue()
        playQueueIndex(0L)
    }

    private fun nextIndex(): Int? {
        if (queueUris.isEmpty()) return null
        if (queueShuffle) {
            val candidates = queueUris.indices.filter { it != queueIndex }
            return candidates.randomOrNull()
        }
        return (queueIndex + 1).takeIf { it < queueUris.size }
    }

    private fun playQueueIndex(startPositionMs: Long) {
        val uri = queueUris.getOrNull(queueIndex) ?: return
        trackPreferencesAppliedUri = null
        val exoPlayer = getOrCreate()
        persist(force = true)
        _state.value = _state.value.copy(uri = uri, errorMessage = null)
        exoPlayer.setMediaItem(mediaItemWithSavedSubtitle(uri), startPositionMs.coerceAtLeast(0L))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        publish()
        persist(force = true)
    }

    private fun clearQueueState() {
        if (queueRestored || queueUris.isNotEmpty()) sessionStore.clearQueue()
        queueRestored = false
        queueUris = emptyList()
        queueIndex = -1
        queueShuffle = false
        queueRepeatOne = false
        queueAutoAdvance = true
        trackPreferencesAppliedUri = null
    }

    fun currentPositionMs(): Long = player?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs

    /** Apply a named listening curve to the service-owned audio session. */
    fun setEqualizer(preset: String, enabled: Boolean, customBands: IntArray? = null) {
        val editor = audioPrefs.edit().putString("preset", preset).putBoolean("enabled", enabled)
        if (customBands != null && customBands.size == 5) editor.putString("custom_bands", customBands.joinToString(","))
        editor.apply()
        val eq = equalizer ?: return
        try {
            eq.enabled = false
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            val curves = mapOf(
                "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
                "Bass Boost" to listOf(6f, 4f, 0f, 0f, 1f),
                "Vocal" to listOf(-2f, 0f, 4f, 3f, 0f),
                "Rock" to listOf(4f, 2f, -1f, 3f, 5f),
                "Classical" to listOf(3f, 1f, -1f, 2f, 4f),
                "Cinema" to listOf(3f, 0f, 2f, 3f, 2f),
            )
            val savedCustom = customBands ?: audioPrefs.getString("custom_bands", null)
                ?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 5 }?.toIntArray()
            val curve = if (preset == "Custom" && savedCustom != null) {
                savedCustom.map { it.toFloat() }
            } else curves[preset] ?: curves.getValue("Flat")
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            for (band in 0 until bands) {
                val position = if (bands == 1) 2f else band * 4f / (bands - 1)
                val left = kotlin.math.floor(position).toInt().coerceIn(0, 4)
                val right = (left + 1).coerceAtMost(4)
                val fraction = position - left
                val db = curve[left] + (curve[right] - curve[left]) * fraction
                val level = (db * 100f).toInt().coerceIn(minLevel, maxLevel).toShort()
                eq.setBandLevel(band.toShort(), level)
            }
            eq.enabled = enabled
        } catch (_: RuntimeException) {
            // Some OEM audio effect implementations reject runtime updates.
            // Playback remains unaffected and the next player session retries.
        }
    }

    private fun attachEqualizer(audioSessionId: Int) {
        runCatching { equalizer?.release() }
        equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        setEqualizer(
            audioPrefs.getString("preset", "Flat") ?: "Flat",
            audioPrefs.getBoolean("enabled", false),
            null,
        )
    }

    private fun applySavedTrackPreferences(uri: String, tracks: Tracks) {
        val preference = sessionStore.readTrackPreferences(uri) ?: return
        val exoPlayer = player ?: return
        if (!exoPlayer.availableCommands.contains(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)) return

        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        var changed = false

        val audio = findTrack(tracks, C.TRACK_TYPE_AUDIO, preference.audioLanguage, preference.audioLabel)
        if (audio != null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .addOverride(TrackSelectionOverride(audio.group.mediaTrackGroup, audio.index))
            changed = true
        }

        if (preference.subtitlesDisabled) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            changed = true
        } else {
            val subtitle = findTrack(tracks, C.TRACK_TYPE_TEXT, preference.subtitleLanguage, preference.subtitleLabel)
            if (subtitle != null) {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .addOverride(TrackSelectionOverride(subtitle.group.mediaTrackGroup, subtitle.index))
                changed = true
            }
        }

        if (changed) exoPlayer.setTrackSelectionParameters(builder.build())
    }

    private fun persistSelectedTrackPreferences(uri: String, tracks: Tracks) {
        val audio = selectedTrack(tracks, C.TRACK_TYPE_AUDIO)
        val subtitle = selectedTrack(tracks, C.TRACK_TYPE_TEXT)
        val textDisabled = player?.trackSelectionParameters?.disabledTrackTypes?.contains(C.TRACK_TYPE_TEXT) == true
        if (audio == null && subtitle == null && !textDisabled) return
        sessionStore.writeTrackPreferences(
            uri = uri,
            audioLanguage = audio?.format?.language,
            audioLabel = audio?.format?.label,
            subtitleLanguage = subtitle?.format?.language,
            subtitleLabel = subtitle?.format?.label,
            subtitlesDisabled = textDisabled,
        )
    }

    private data class SelectedTrack(val group: Tracks.Group, val index: Int, val format: androidx.media3.common.Format)

    private fun selectedTrack(tracks: Tracks, type: Int): SelectedTrack? {
        for (group in tracks.groups) {
            if (group.type != type) continue
            for (index in 0 until group.length) {
                if (group.isTrackSelected(index)) return SelectedTrack(group, index, group.getTrackFormat(index))
            }
        }
        return null
    }

    private fun findTrack(tracks: Tracks, type: Int, language: String?, label: String?): SelectedTrack? {
        val normalizedLanguage = language?.trim()?.lowercase()
        val normalizedLabel = label?.trim()?.lowercase()
        var fallback: SelectedTrack? = null
        for (group in tracks.groups) {
            if (group.type != type) continue
            for (index in 0 until group.length) {
                if (!group.isTrackSupported(index)) continue
                val format = group.getTrackFormat(index)
                val candidate = SelectedTrack(group, index, format)
                if (normalizedLanguage != null && format.language?.lowercase() == normalizedLanguage &&
                    (normalizedLabel == null || format.label?.lowercase() == normalizedLabel)) return candidate
                if (fallback == null && normalizedLanguage != null && format.language?.lowercase() == normalizedLanguage) fallback = candidate
                if (fallback == null && normalizedLabel != null && format.label?.lowercase() == normalizedLabel) fallback = candidate
            }
        }
        return fallback
    }

    /** Position saved from the previous app process, but only for this exact media URI. */

    private fun restoreQueueIfNeeded() {
        if (queueRestored) return
        val snapshot = sessionStore.readQueue() ?: run {
            queueRestored = true
            return
        }
        queueUris = snapshot.uris
        queueIndex = snapshot.index.coerceIn(0, queueUris.lastIndex)
        queueShuffle = snapshot.shuffle
        queueRepeatOne = snapshot.repeatOne
        queueAutoAdvance = snapshot.autoAdvance
        queueRestored = true
    }

    private fun persistQueue() {
        if (queueUris.isEmpty()) {
            sessionStore.clearQueue()
            return
        }
        sessionStore.writeQueue(
            uris = queueUris,
            index = queueIndex,
            shuffle = queueShuffle,
            repeatOne = queueRepeatOne,
            autoAdvance = queueAutoAdvance,
        )
    }

    fun savedPositionFor(uri: String): Long {
        val saved = sessionStore.read()
        return if (saved.uri == uri) saved.positionMs else 0L
    }

    /** Playback speed saved from the previous app process. */
    fun savedPlaybackSpeed(): Float = sessionStore.read().playbackSpeed

    /** Snapshot used by the MediaSession resumption callback. */
    fun savedPlaybackSnapshot(): PlaybackSnapshot = sessionStore.read()

    fun currentUri(): String? = player?.currentMediaItem?.localConfiguration?.uri?.toString() ?: _state.value.uri

    fun pause() {
        player?.pause()
        publish()
        persist(force = true)
    }

    fun resume() {
        getOrCreate().play()
        publish()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs.coerceAtLeast(0L))
        publish()
        persist(force = true)
    }

    fun setPlaybackSpeed(speed: Float) {
        getOrCreate().setPlaybackSpeed(normalizePlaybackSpeed(speed))
        publish()
        persist(force = true)
    }

    fun isPlaying(): Boolean = player?.isPlaying == true

    fun stopAndClear() {
        val exoPlayer = player
        clearingPlayback = true
        try {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
            _state.value = PlaybackState()
            sessionStore.clear()
            clearQueueState()
            lastPersistedUri = null
            lastPersistedPositionMs = -1L
        } finally {
            clearingPlayback = false
        }
    }

    /**
     * Retry the current media item without losing the user's last position.
     * This is deliberately centralized so every playback surface gets the same
     * recovery behavior.
     */
    fun retry() {
        val exoPlayer = player ?: return
        val currentItem = exoPlayer.currentMediaItem ?: return
        val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        val uri = currentItem.localConfiguration?.uri?.toString() ?: return

        _state.value = _state.value.copy(errorMessage = null, uri = uri)
        exoPlayer.setMediaItem(currentItem, positionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        publish()
        persist(force = true)
    }

    /** Called when the app no longer needs the decoder. State is persisted first. */
    fun release() {
        persist(force = true)
        player?.removeListener(internalListener)
        runCatching { equalizer?.release() }
        equalizer = null
        player?.release()
        player = null
        tickerJob?.cancel()
        tickerJob = null
        // Do not cancel the manager scope: this object is application-scoped and
        // may legitimately recreate a player later in the same process.
        publish()
    }

    fun addListener(listener: Player.Listener) {
        if (listeners.add(listener)) player?.addListener(listener)
    }

    fun removeListener(listener: Player.Listener) {
        if (listeners.remove(listener)) player?.removeListener(listener)
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(1000)
                if (player?.isPlaying == true) {
                    // Position is high-frequency UI state; disk persistence is not.
                    // Avoid SharedPreferences writes every second while preserving
                    // a recent resume point if the process disappears unexpectedly.
                    publish()
                    persistIfNeeded()
                }
            }
        }
    }

    private fun publish() {
        val p = player
        _state.value = PlaybackState(
            uri = p?.currentMediaItem?.localConfiguration?.uri?.toString() ?: _state.value.uri,
            positionMs = p?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs,
            durationMs = p?.duration?.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L,
            isPlaying = p?.isPlaying == true,
            playbackState = p?.playbackState ?: Player.STATE_IDLE,
            playbackSpeed = p?.playbackParameters?.speed ?: _state.value.playbackSpeed,
            errorMessage = _state.value.errorMessage,
        )
    }

    private fun persistIfNeeded() {
        val uri = currentUri() ?: return
        val position = currentPositionMs()
        if (uri != lastPersistedUri || lastPersistedPositionMs < 0L ||
            kotlin.math.abs(position - lastPersistedPositionMs) >= PERSIST_POSITION_DELTA_MS
        ) {
            persist(force = false)
        }
    }

    private fun persist(force: Boolean = false) {
        val uri = currentUri() ?: return
        val position = currentPositionMs()
        if (!force && uri == lastPersistedUri &&
            lastPersistedPositionMs >= 0L &&
            kotlin.math.abs(position - lastPersistedPositionMs) < PERSIST_POSITION_DELTA_MS
        ) return

        val duration = player?.duration?.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
        // Keep the session store consistent with the library's 95% completion
        // rule. A finished item should not reappear as a resumable session after
        // process death or Android-driven MediaSession resumption.
        if (duration > 0L && position >= (duration * 0.95f).toLong()) {
            sessionStore.clear()
            lastPersistedUri = null
            lastPersistedPositionMs = -1L
            return
        }

        val snapshot = PlaybackSnapshot(
            uri = uri,
            title = player?.currentMediaItem?.mediaMetadata?.title?.toString()
                ?.takeIf { it.isNotBlank() },
            positionMs = position,
            playbackSpeed = normalizePlaybackSpeed(player?.playbackParameters?.speed ?: _state.value.playbackSpeed),
        )
        sessionStore.write(snapshot)
        lastPersistedUri = uri
        lastPersistedPositionMs = position
    }

    /** Lightweight, opt-in diagnostics for measuring real playback behavior without log spam. */
    fun snapshot(): PlaybackDiagnostics = PlaybackDiagnostics(
        uri = currentUri(),
        positionMs = currentPositionMs(),
        durationMs = player?.duration?.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L,
        playbackState = player?.playbackState ?: Player.STATE_IDLE,
        isPlaying = player?.isPlaying == true,
        bufferedPositionMs = player?.bufferedPosition?.coerceAtLeast(0L) ?: 0L,
        bufferedPercentage = player?.bufferedPercentage?.coerceIn(0, 100) ?: 0,
        playbackSpeed = player?.playbackParameters?.speed ?: _state.value.playbackSpeed,
        hasError = _state.value.errorMessage != null,
    )

    companion object {
        private const val PERSIST_POSITION_DELTA_MS = 10_000L
    }
}

data class PlaybackDiagnostics(
    val uri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackState: Int = Player.STATE_IDLE,
    val isPlaying: Boolean = false,
    val bufferedPositionMs: Long = 0L,
    val bufferedPercentage: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val hasError: Boolean = false,
)

data class PlaybackState(
    val uri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
)
