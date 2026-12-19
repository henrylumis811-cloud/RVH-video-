package com.rvh.video.player

/** Small, serializable description of the last global playback session. */
data class PlaybackSnapshot(
    val uri: String? = null,
    val title: String? = null,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
)

/** Keep persisted and runtime playback speed values finite and within Media3's supported UI range. */
internal fun normalizePlaybackSpeed(speed: Float): Float =
    if (speed.isFinite()) speed.coerceIn(0.25f, 4.0f) else 1.0f
