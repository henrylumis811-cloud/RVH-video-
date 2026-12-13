package com.rvh.video.ui.shorts

import android.content.ComponentCallbacks2
import android.content.res.Configuration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.PlayerView
import androidx.media3.common.Player
import com.rvh.video.RvhViewModelFactory
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory
import com.rvh.video.player.ShortsPlayerPool
import com.rvh.video.data.local.AppSettings
import com.rvh.video.ui.components.RecategorizeMenu
import com.rvh.video.ui.theme.ShortsAccent
import com.rvh.video.ui.theme.DangerRed
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.TextPrimary
import com.rvh.video.ui.theme.TextSecondary
import com.rvh.video.ui.theme.Surface0
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortsScreen(
    initialVideoUri: String? = null,
    viewModel: ShortsViewModel = viewModel(
        factory = RvhViewModelFactory(LocalContext.current.applicationContext as android.app.Application)
    ),
    onAddToCollection: (LocalVideoEntity) -> Unit = {},
    onToggleWatchLater: (String, Boolean) -> Unit = { _, _ -> },
    onOpenDetails: (String) -> Unit = {},
    onInitialVideoOpened: () -> Unit = {},
) {
    val shorts by viewModel.shorts.collectAsStateWithLifecycle()
    val sessionReady by viewModel.sessionReady.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val settings = remember { AppSettings(context.applicationContext) }
    val pool = remember { ShortsPlayerPool(context) }
    val pagerState = rememberPagerState(pageCount = { shorts.size })
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestShorts = rememberUpdatedState(shorts)
    var initialDestinationResolved by remember { mutableStateOf(false) }
    var showFeedPreferences by remember { mutableStateOf(false) }

    // Every Shorts opening gets a fresh smart queue. The underlying library order
    // remains untouched, so this only affects the Shorts viewing session.
    LaunchedEffect(Unit) {
        viewModel.startNewSession(
            excludedUris = settings.hiddenShortUris,
            excludedFolders = settings.hiddenShortFolders,
        )
    }

    // Restore the previous Shorts destination quietly. There is deliberately
    // no Continue/Start Over prompt: reopening Shorts goes straight to the
    // last watched Short and resumes its saved timestamp automatically.
    // A direct launch from Home takes precedence over the previous session.
    LaunchedEffect(shorts, initialVideoUri, sessionReady) {
        if (!sessionReady || shorts.isEmpty()) return@LaunchedEffect

        val requestedIndex = initialVideoUri
            ?.let { uri -> shorts.indexOfFirst { it.uri == uri } }
            ?.takeIf { it >= 0 }

        // A new ACTION_VIEW can arrive while Shorts is already on screen. Its
        // requested URI must take precedence even after the first destination
        // has been resolved for this composition.
        if (requestedIndex != null) {
            if (pagerState.currentPage != requestedIndex) pagerState.scrollToPage(requestedIndex)
            initialDestinationResolved = true
            onInitialVideoOpened()
            return@LaunchedEffect
        }
        if (initialDestinationResolved) return@LaunchedEffect

        val savedIndex = settings.lastShortUri
            ?.let { uri -> shorts.indexOfFirst { it.uri == uri } }
            ?.takeIf { it >= 0 }
        val targetIndex = savedIndex ?: 0
        if (pagerState.currentPage != targetIndex) pagerState.scrollToPage(targetIndex)
        initialDestinationResolved = true
    }

    var activeCommentSheetUri by remember { mutableStateOf<String?>(null) }

    // Pool follows the settled page, not every intermediate scroll frame —
    // building/tearing down players mid-fling would be wasted work.
    LaunchedEffect(pagerState, shorts, initialDestinationResolved) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { index ->
                pool.onPageSettled(index) { i -> shorts.getOrNull(i)?.uri }
                if (!initialDestinationResolved) return@collect
                shorts.getOrNull(index)?.uri?.let { uri ->
                    val previousUri = settings.lastShortUri
                    val savedPosition = if (previousUri == uri) settings.lastShortPositionMs else 0L
                    if (previousUri != uri) settings.lastShortPositionMs = 0L
                    settings.lastShortUri = uri
                    val player = pool.playerFor(index)
                    if (savedPosition > 0L && player != null) {
                        player.seekTo(savedPosition)
                    }
                }
            }
    }

    // Stop audio/video immediately when a swipe begins, rather than letting
    // the outgoing Short continue underneath the incoming page during the
    // pager animation. Re-activate the settled page when the gesture ends;
    // this also handles cancelled swipes without leaving playback paused.
    LaunchedEffect(pagerState, shorts) {
        snapshotFlow { pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    pool.pauseForPageTransition()
                } else if (initialDestinationResolved && shorts.isNotEmpty()) {
                    pool.onPageSettled(pagerState.settledPage) { i -> shorts.getOrNull(i)?.uri }
                }
            }
    }

    // Persist the active timestamp periodically so process death or an abrupt
    // interruption loses at most a short interval of viewing progress.
    LaunchedEffect(pagerState, shorts, sessionReady) {
        while (true) {
            delay(1_000)
            val index = pagerState.settledPage
            val uri = shorts.getOrNull(index)?.uri
            val player = pool.playerFor(index)
            if (uri != null && uri == settings.lastShortUri && player != null && player.currentPosition > 0L) {
                settings.lastShortPositionMs = player.currentPosition
            }
        }
    }

    // Android memory-pressure callbacks release speculative neighbor players
    // while preserving the currently visible Short and its playback position.
    DisposableEffect(context, pagerState) {
        val appContext = context.applicationContext
        val callbacks = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            override fun onLowMemory() {
                pool.onMemoryPressure(pagerState.settledPage)
            }

            override fun onTrimMemory(level: Int) {
                if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                    level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                ) {
                    pool.onMemoryPressure(pagerState.settledPage)
                }
            }
        }
        appContext.registerComponentCallbacks(callbacks)
        onDispose { appContext.unregisterComponentCallbacks(callbacks) }
    }

    // Pause everything when the app backgrounds; release on screen teardown.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val index = pagerState.settledPage
                    pool.playerFor(index)?.let { player ->
                        val uri = latestShorts.value.getOrNull(index)?.uri
                        if (uri != null && uri == settings.lastShortUri) {
                            settings.lastShortPositionMs = player.currentPosition.coerceAtLeast(0L)
                        }
                    }
                    pool.pauseAll()
                }
                Lifecycle.Event.ON_RESUME -> pool.resumeAfterLifecycle()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            val index = pagerState.settledPage
            pool.playerFor(index)?.let { player ->
                val uri = latestShorts.value.getOrNull(index)?.uri
                if (uri != null && uri == settings.lastShortUri) {
                    settings.lastShortPositionMs = player.currentPosition.coerceAtLeast(0L)
                }
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            pool.releaseAll()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (shorts.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val video = shorts[page]
                ShortPage(
                    video = video,
                    pool = pool,
                    pageIndex = page,
                    onCommentClick = { activeCommentSheetUri = video.uri },
                    onRecategorize = { viewModel.recategorize(video.uri, it) },
                    onToggleFavorite = { viewModel.toggleFavorite(video.uri, !video.isFavorite) },
                    onAddToCollection = { onAddToCollection(video) },
                    onToggleWatchLater = { onToggleWatchLater(video.uri, !video.isWatchLater) },
                    onOpenDetails = { onOpenDetails(video.uri) },
                    onShare = { shareVideo(context, video) },
                    onHideFromShorts = {
                        settings.hideShort(video.uri)
                        viewModel.hideFromCurrentSession(video.uri)
                    },
                    onHideFolderFromShorts = {
                        settings.hideShortFolder(video.folderName)
                        viewModel.hideFolderFromCurrentSession(video.folderName)
                    },
                )
            }
        }

        val hiddenShortCount = settings.hiddenShortUris.size
        val hiddenFolderCount = settings.hiddenShortFolders.size
        if (hiddenShortCount > 0 || hiddenFolderCount > 0) {
            TextButton(
                onClick = { showFeedPreferences = true },
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) {
                Text("MANAGE SHORTS FILTERS", color = Color.White)
            }
        }

        if (showFeedPreferences) {
            Dialog(onDismissRequest = { showFeedPreferences = false }) {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                    color = Surface0,
                    tonalElevation = 8.dp,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Shorts feed preferences", style = RvhType.ScreenTitle, color = TextPrimary)
                        Text(
                            "$hiddenShortCount hidden video(s) and $hiddenFolderCount hidden folder(s). Your original library files are untouched.",
                            style = RvhType.Body,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { showFeedPreferences = false }) {
                                Text("CLOSE", color = TextSecondary)
                            }
                            TextButton(onClick = {
                                settings.clearShortsFeedExclusions()
                                showFeedPreferences = false
                                viewModel.startNewSession()
                            }) {
                                Text("RESTORE ALL", color = ShortsAccent)
                            }
                        }
                    }
                }
            }
        }

        if (shorts.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (!sessionReady) "Preparing your Shorts feed…" else "No Shorts to show",
                    style = RvhType.ScreenTitle,
                    color = TextPrimary,
                )
                if (sessionReady) {
                    Text(
                        if (hiddenShortCount > 0 || hiddenFolderCount > 0)
                            "Your library is safe. Restore hidden content or add more videos to Shorts."
                        else
                            "Add or classify videos as Shorts to start watching here.",
                        style = RvhType.Body,
                        color = TextSecondary,
                    )
                    if (settings.hiddenShortUris.isNotEmpty() || settings.hiddenShortFolders.isNotEmpty()) {
                        TextButton(onClick = {
                            settings.clearShortsFeedExclusions()
                            viewModel.startNewSession()
                        }) {
                            Text("RESTORE HIDDEN CONTENT", color = ShortsAccent)
                        }
                    }
                }
            }
        }

        activeCommentSheetUri?.let { uri ->
            ShortsCommentsPopup(videoUri = uri, onDismiss = { activeCommentSheetUri = null })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortPage(
    video: LocalVideoEntity,
    pool: ShortsPlayerPool,
    pageIndex: Int,
    onCommentClick: () -> Unit,
    onRecategorize: (VideoCategory) -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCollection: () -> Unit = {},
    onToggleWatchLater: () -> Unit = {},
    onOpenDetails: () -> Unit = {},
    onShare: () -> Unit = {},
    onHideFromShorts: () -> Unit = {},
    onHideFolderFromShorts: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var playbackError by remember(video.uri) { mutableStateOf(false) }
    var bufferingStalled by remember(video.uri) { mutableStateOf(false) }
    var isBuffering by remember(video.uri) { mutableStateOf(false) }
    var retryingPlayback by remember(video.uri) { mutableStateOf(false) }
    val pagePlayer = pool.playerFor(pageIndex)

    // Tracks whether the user has manually paused this page — separate
    // from the pool's own playWhenReady state, since the pool doesn't
    // expose playback-state callbacks and this only needs to reflect
    // taps on THIS page, not every player-pool event.
    // Re-entering a page must reflect its persisted pool intent, not assume
    // autoplay. Otherwise the HUD can show Play while the player stays paused.
    var isPlaying by remember(video.uri, pageIndex) {
        mutableStateOf(!pool.isUserPaused(pageIndex))
    }

    // Observe the active pooled player's real Media3 state and errors.
    // The listener is detached whenever the player changes or this page leaves.
    DisposableEffect(pagePlayer) {
        isBuffering = pagePlayer?.playbackState == Player.STATE_BUFFERING
        val listener = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackError = true
                bufferingStalled = false
                retryingPlayback = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = false
                    bufferingStalled = false
                    retryingPlayback = false
                }
                if (playbackState == Player.STATE_IDLE) {
                    bufferingStalled = false
                }
            }
        }
        pagePlayer?.addListener(listener)
        onDispose { pagePlayer?.removeListener(listener) }
    }

    // A brief buffer is normal. Only surface recovery after eight continuous
    // seconds of buffering while this page is meant to be playing.
    LaunchedEffect(pagePlayer, isBuffering, isPlaying) {
        if (isBuffering && isPlaying && pagePlayer != null) {
            delay(8_000)
            if (pagePlayer.playbackState == Player.STATE_BUFFERING &&
                pagePlayer.playWhenReady &&
                !pool.isUserPaused(pageIndex)
            ) {
                bufferingStalled = true
            }
        } else {
            bufferingStalled = false
        }
    }

    var showPauseFlash by remember { mutableStateOf(false) }
    var progress by remember(video.uri) { mutableFloatStateOf(0f) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var seekBarExpanded by remember { mutableStateOf(false) }

    // Polls position while playing and not being manually dragged — same
    // pattern as BackgroundPlaybackBar's progress bar, since Media3 has no
    // lightweight "position changed" callback to subscribe to instead.
    LaunchedEffect(pageIndex, isPlaying, isDraggingSeek) {
        while (isPlaying && !isDraggingSeek) {
            val player = pool.playerFor(pageIndex)
            // Only the actively playing page needs a 5 Hz progress loop.
            // Neighbor players are preloaded/paused and should not trigger
            // needless Compose state writes while the user swipes.
            if (player?.isPlaying == true && player.duration > 0) {
                progress = (player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f)
            }
            delay(200)
        }
    }

    // Tap-to-pause flash icon auto-hides shortly after appearing, TikTok-style.
    LaunchedEffect(showPauseFlash) {
        if (showPauseFlash) {
            delay(500)
            showPauseFlash = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                role = Role.Button,
                onClick = {
                    val player = pool.playerFor(pageIndex) ?: return@combinedClickable
                    isPlaying = !isPlaying
                    pool.setUserPlaybackIntent(pageIndex, isPlaying)
                    showPauseFlash = true
                },
                onLongClick = { menuExpanded = true }
            )
            .semantics {
                contentDescription = "${video.displayName.substringBeforeLast('.')} video player"
                stateDescription = if (isPlaying) "Playing" else "Paused"
            }
    ) {
        // Player surface for this page — pool.playerFor returns null until
        // onPageSettled has built one for this index (current ± radius).
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { PlayerView(it).apply { useController = false } },
            update = { it.player = pool.playerFor(pageIndex) }
        )

        if (playbackError || bufferingStalled) {
            Column(
                modifier = Modifier.align(Alignment.Center)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.74f))
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (playbackError) "This video couldn't play" else "Video is taking too long to load",
                    color = Color.White,
                    style = RvhType.Body,
                )
                TextButton(
                    enabled = !retryingPlayback,
                    onClick = {
                        val player = pool.playerFor(pageIndex) ?: return@TextButton
                        retryingPlayback = true
                        playbackError = false
                        bufferingStalled = false
                        val resumePosition = player.currentPosition.coerceAtLeast(0L)
                        player.playWhenReady = false
                        player.seekTo(resumePosition)
                        player.prepare()
                        player.playWhenReady = !pool.isUserPaused(pageIndex)
                    }
                ) {
                    Text(if (retryingPlayback) "RETRYING…" else "TRY AGAIN", color = ShortsAccent)
                }
            }
        }

        // Show brief feedback after a tap. When playback is paused, keep the
        // play affordance visible so the paused state is obvious and recoverable.
        AnimatedVisibility(
            visible = showPauseFlash || !isPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Playing" else "Paused. Tap to play",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Bottom gradient scrim so caption/actions stay legible over any video content.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                        startY = 400f
                    )
                )
        )

        // Keep the footage unobstructed: do not render decorative controls
        // that have no action wired to them.

        // Right action rail: clear touch targets with restrained contrast
        // so the controls remain legible without competing with the video.
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Keep the action rail clearly above the playback timeline.
                .padding(end = 12.dp, bottom = 205.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ActionRailItem(
                icon = Icons.Filled.Favorite,
                tint = if (video.isFavorite) DangerRed else Color.White,
                label = if (video.isFavorite) "Liked" else "Like",
                stateDescription = if (video.isFavorite) "Added to favorites" else "Not in favorites",
                onClick = onToggleFavorite
            )
            ActionRailItem(
                icon = Icons.AutoMirrored.Filled.Comment,
                tint = Color.White,
                label = "Comments",
                onClick = onCommentClick
            )
            ActionRailItem(
                icon = Icons.Filled.Share,
                tint = Color.White,
                label = "Share",
                onClick = onShare
            )
        }

        // Compact, honest metadata: this is a local library video, so do not
        // invent creator names, descriptions, or engagement data that do not
        // exist in the media record. Keep the title clear of the seek surface.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 62.dp, end = 92.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = video.displayName.substringBeforeLast('.'),
                style = RvhType.CardTitle,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.38f))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = video.effectiveCategory.name.replace("_", " "),
                        style = RvhType.Meta,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Text(
                    text = formatShortDuration(video.durationMs),
                    style = RvhType.Meta,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                )
                if (video.widthPx > 0 && video.heightPx > 0) {
                    Text(
                        text = "${video.widthPx}×${video.heightPx}",
                        style = RvhType.Meta,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }
            }
        }

        // TikTok-style timeline positioned immediately above the Shorts title.
        // Its larger touch target remains easy to scrub; the action rail sits above it.
        val seekTrackHeight by animateDpAsState(
            targetValue = if (seekBarExpanded || isDraggingSeek) 7.dp else 3.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
            label = "shortsSeekTrackHeight"
        )
        val seekFillFraction by animateFloatAsState(
            targetValue = progress,
            animationSpec = spring(dampingRatio = 1f, stiffness = 900f),
            label = "shortsSeekProgress"
        )
        LaunchedEffect(seekBarExpanded, isDraggingSeek) {
            if (seekBarExpanded && !isDraggingSeek) {
                delay(1600)
                seekBarExpanded = false
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 10.dp, top = 0.dp, end = 10.dp, bottom = 145.dp)
                .height(42.dp)
                .semantics {
                    contentDescription = "Short playback position"
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                    setProgress { target ->
                        val fraction = target.coerceIn(0f, 1f)
                        progress = fraction
                        seekBarExpanded = true
                        pool.playerFor(pageIndex)?.let { player ->
                            if (player.duration > 0) player.seekTo((fraction * player.duration).toLong())
                        }
                        true
                    }
                }
                // One gesture recognizer owns the seek track. Separate tap and drag
                // detectors on the same surface can compete for the same pointer stream.
                // Horizontal movement seeks; vertical movement is left to the pager.
                .pointerInput(pageIndex) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val trackWidth = size.width.toFloat().coerceAtLeast(1f)
                        val touchSlop = viewConfiguration.touchSlop
                        var dragging = false
                        var cancelledByVerticalMotion = false
                        var finished = false
                        try {
                            while (!finished) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y

                                if (change.pressed) {
                                    if (!dragging && !cancelledByVerticalMotion &&
                                        (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop)
                                    ) {
                                        if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                                            dragging = true
                                            isDraggingSeek = true
                                            seekBarExpanded = true
                                        } else {
                                            cancelledByVerticalMotion = true
                                        }
                                    }
                                    if (dragging) {
                                        change.consume()
                                        progress = (change.position.x / trackWidth).coerceIn(0f, 1f)
                                    }
                                } else {
                                    if (!cancelledByVerticalMotion) {
                                        change.consume()
                                        val fraction = (change.position.x / trackWidth).coerceIn(0f, 1f)
                                        progress = fraction
                                        seekBarExpanded = true
                                        pool.playerFor(pageIndex)?.let { player ->
                                            if (player.duration > 0) {
                                                player.seekTo((fraction * player.duration).toLong())
                                            }
                                        }
                                    }
                                    finished = true
                                }
                            }
                        } finally {
                            if (dragging) isDraggingSeek = false
                        }
                    }
                },
            contentAlignment = Alignment.BottomStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(seekTrackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (seekBarExpanded || isDraggingSeek) 0.45f else 0.3f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(seekFillFraction.coerceIn(0f, 1f))
                    .height(seekTrackHeight)
                    .clip(CircleShape)
                    .background(ShortsAccent)
            )
        }

        RecategorizeMenu(
            expanded = menuExpanded,
            currentCategory = video.effectiveCategory,
            onDismiss = { menuExpanded = false },
            onAddToCollection = onAddToCollection,
            isWatchLater = video.isWatchLater,
            onToggleWatchLater = onToggleWatchLater,
            onDetails = onOpenDetails,
            onHideFromShorts = onHideFromShorts,
            onHideFolderFromShorts = onHideFolderFromShorts,
            onSelect = { onRecategorize(it); menuExpanded = false }
        )
    }
}


private fun formatShortDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun shareVideo(context: android.content.Context, video: LocalVideoEntity) {
    val uri = runCatching { android.net.Uri.parse(video.uri) }.getOrNull() ?: return
    val title = video.displayName.substringBeforeLast('.')
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, title)
        putExtra(Intent.EXTRA_TEXT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share video"))
    }.onFailure {
        Toast.makeText(context, "No app available to share this video", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun ActionRailItem(
    icon: ImageVector,
    tint: Color,
    label: String,
    stateDescription: String? = null,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = label
                    stateDescription?.let { this.stateDescription = it }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        Text(label, style = RvhType.Stat, color = Color.White)
    }
}

