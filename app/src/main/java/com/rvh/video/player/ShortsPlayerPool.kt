package com.rvh.video.player

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Shorts needs several ExoPlayer instances alive at once (current page +
 * immediate neighbors) so swiping feels instant rather than showing a
 * loading spinner each time — but keeping ALL scanned shorts' players
 * alive would blow memory on the low-end/older devices this app has to
 * run on (Android 8.0 floor). This pool enforces a hard cap: only pages
 * within [poolRadius] of the current index keep a live player; anything
 * further gets released outright, not just paused.
 *
 * Backed by a SnapshotStateMap (not a plain MutableMap): players are built
 * asynchronously inside a coroutine (see ShortsScreen's LaunchedEffect),
 * so a page's AndroidView may already have composed by the time its
 * player exists. AndroidView's `update` block only re-runs on
 * recomposition, and a plain map mutation wouldn't trigger one — the
 * page's video would stay blank. A SnapshotStateMap makes `playerFor`
 * reads inside `update` participate in Compose's snapshot system, so
 * assigning a player after the fact correctly triggers recomposition.
 */
class ShortsPlayerPool(
    private val context: Context,
    private val poolRadius: Int = 1,
) {
    private val appContext = context.applicationContext
    private val isLowRamDevice = (appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice
    // Low-RAM devices keep only the visible page. Other devices retain the
    // immediate neighbors for responsive swipes.
    private val effectivePoolRadius = if (isLowRamDevice) 0 else poolRadius.coerceAtLeast(0)
    private val players = mutableStateMapOf<Int, ExoPlayer>()
    private val lifecyclePlayingIndices = mutableSetOf<Int>()
    // Explicit pause choices are associated with media identity; unvisited items autoplay.
    private val userPausedUrisByIndex = mutableMapOf<Int, String>()

    /** Call whenever the pager settles on a new page. Builds players for the new window, releases the rest. */
    fun onPageSettled(currentIndex: Int, urisByIndex: (Int) -> String?) {
        val keepIndices = (currentIndex - effectivePoolRadius..currentIndex + effectivePoolRadius).toSet()

        // Release anything outside the window first — frees memory before
        // we potentially allocate new players for the new window.
        val toRelease = players.keys.filterNot { it in keepIndices }
        toRelease.forEach { index ->
            // A released page must not remain queued for lifecycle resume.
            // Otherwise a later page reusing the same index could start
            // unexpectedly after the Activity returns to the foreground.
            lifecyclePlayingIndices.remove(index)
            players.remove(index)?.release()
        }

        keepIndices.forEach { index ->
            val uri = urisByIndex(index) ?: return@forEach
            val player = players.getOrPut(index) {
                ExoPlayer.Builder(appContext)
                    // Shorts use the same system audio-focus contract as the
                    // main player: duck/pause for competing audio and pause
                    // when headphones or an external audio route disconnects.
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(C.USAGE_MEDIA)
                            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                            .build(),
                        true,
                    )
                    .setHandleAudioBecomingNoisy(true)
                    .build()
            }
            val currentUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentUri != uri) {
                // A pager index can be reused after feed filtering/reordering.
                // Neither the old pause choice nor a queued lifecycle resume may
                // leak into the new media item occupying that slot.
                userPausedUrisByIndex.remove(index)
                lifecyclePlayingIndices.remove(index)
                player.setMediaItem(MediaItem.fromUri(uri))
                player.repeatMode = Player.REPEAT_MODE_ONE
            }

            // Keep adjacent player objects and their media items ready for a
            // fast hand-off, but do not prepare their renderers/decoders yet.
            // Preparing both neighbors can reserve multiple video decoders on
            // memory-constrained phones even though those players never render.
            if (index == currentIndex && player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }

            // Only the settled page is allowed to advance. A neighbor is
            // prepared when it becomes current, not while it is off-screen.
            player.playWhenReady = index == currentIndex && !isUserPaused(index)
        }
    }

    /**
     * Stops every Shorts player as soon as a pager gesture begins. The settled
     * page is re-activated when scrolling ends, so a cancelled swipe resumes
     * the original page and a completed swipe starts only the destination.
     *
     * This is deliberately separate from pauseAll(): a navigation gesture is
     * not an Activity lifecycle event and must not queue a lifecycle resume.
     */
    fun pauseForPageTransition() {
        lifecyclePlayingIndices.clear()
        players.values.forEach { player ->
            player.playWhenReady = false
        }
    }

    /**
     * Called by the host when Android reports memory pressure. Keep the
     * currently visible player alive, but release every speculative neighbor.
     * The next settled-page update can rebuild the small prewarm window.
     */
    fun onMemoryPressure(currentIndex: Int) {
        lifecyclePlayingIndices.clear()
        val toRelease = players.keys.filter { it != currentIndex }
        toRelease.forEach { index ->
            players.remove(index)?.release()
            userPausedUrisByIndex.remove(index)
        }
        players[currentIndex]?.playWhenReady = players[currentIndex]?.playWhenReady == true &&
            !isUserPaused(currentIndex)
    }

    /** Returns the number of currently allocated decoders/player instances. */
    fun activePlayerCount(): Int = players.size

    fun playerFor(index: Int): ExoPlayer? = players[index]

    /** Returns the user's explicit pause override for a page, if one exists. */
    fun isUserPaused(index: Int): Boolean {
        val currentUri = players[index]?.currentMediaItem?.localConfiguration?.uri?.toString()
        return currentUri != null && userPausedUrisByIndex[index] == currentUri
    }

    /**
     * Persists the user's explicit pause/play choice for a short page.
     * A paused page stays paused when the user swipes away and later returns;
     * explicitly playing it again clears that override.
     */
    fun setUserPlaybackIntent(index: Int, isPlaying: Boolean) {
        val player = players[index]
        val currentUri = player?.currentMediaItem?.localConfiguration?.uri?.toString()
        if (isPlaying) {
            userPausedUrisByIndex.remove(index)
        } else {
            if (currentUri != null) userPausedUrisByIndex[index] = currentUri
            lifecyclePlayingIndices.remove(index)
        }
        player?.playWhenReady = isPlaying
    }

    /**
     * Pauses the pool for an Activity lifecycle transition while remembering
     * which pages were actually playing. This lets the active Short resume
     * after a transient background/foreground transition without overriding
     * a user's intentional pause.
     */
    fun pauseAll() {
        lifecyclePlayingIndices.clear()
        players.forEach { (index, player) ->
            if (player.playWhenReady) lifecyclePlayingIndices += index
            player.playWhenReady = false
        }
    }

    /** Resumes only players that were playing when the lifecycle pause occurred. */
    fun resumeAfterLifecycle() {
        lifecyclePlayingIndices.forEach { index ->
            players[index]?.playWhenReady = !isUserPaused(index)
        }
        lifecyclePlayingIndices.clear()
    }

    fun releaseAll() {
        lifecyclePlayingIndices.clear()
        userPausedUrisByIndex.clear()
        players.values.forEach { it.release() }
        players.clear()
    }
}
