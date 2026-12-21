package com.rvh.video

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.TextSecondary
import com.rvh.video.ui.theme.glassSurface
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.rvh.video.data.local.AppSettings
import com.rvh.video.data.local.RvhDatabase
import com.rvh.video.data.local.VideoRepository
import com.rvh.video.data.classification.ExternalVideoResolver
import com.rvh.video.data.model.VideoCategory
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.player.PipController
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.rvh.video.ui.components.MediaPermissionGate
import com.rvh.video.ui.components.GlobalMiniPlayer
import com.rvh.video.ui.collections.CollectionPickerDialog
import com.rvh.video.ui.collections.CollectionsScreen
import com.rvh.video.ui.collections.CollectionsViewModel
import com.rvh.video.ui.details.MediaDetailsScreen
import com.rvh.video.ui.details.MediaDetailsViewModel
import com.rvh.video.ui.home.HomeScreen
import com.rvh.video.ui.home.FolderScreen
import com.rvh.video.ui.home.HomeViewModel
import com.rvh.video.ui.home.PlaybackHistoryViewModel
import com.rvh.video.ui.movies.MoviePlayerScreen
import com.rvh.video.ui.movies.MoviesScreen
import com.rvh.video.ui.movies.MoviesViewModel
import com.rvh.video.ui.music.FloatingMiniVideoPlayer
import com.rvh.video.ui.music.MusicScreen
import com.rvh.video.ui.music.MusicVideoPlayerScreen
import com.rvh.video.ui.music.MusicViewModel
import com.rvh.video.ui.profile.ProfileScreen
import com.rvh.video.ui.profile.SupportAndFeedbackScreen
import com.rvh.video.ui.shorts.ShortsScreen
import com.rvh.video.ui.shorts.ShortsViewModel
import com.rvh.video.ui.search.SearchScreen
import com.rvh.video.ui.search.SearchViewModel
import com.rvh.video.ui.theme.RvhVideoTheme
import androidx.activity.compose.BackHandler

class MainActivity : ComponentActivity() {

    private var mediaController: MediaController? = null
    private var openPlaybackFromSystem by mutableStateOf(false)
    private var externalVideoUri by mutableStateOf<String?>(null)

    // Read by the Compose tree so full-screen player content (Movies,
    // Music) can hide its own chrome while the system has us in PiP —
    // isInPictureInPictureMode isn't observable from Compose on its own.
    private var isInPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPlaybackFromSystem = intent?.action == ACTION_OPEN_PLAYBACK
        externalVideoUri = extractExternalVideoUri(intent)
        enableEdgeToEdge()
        requestHighestRefreshRate()

        // Connect the UI to the app's MediaSessionService. The Activity remains
        // a UI client; session lifecycle and system/background media control live
        // outside the Activity lifecycle.
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        MediaController.Builder(this, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    (application as RvhVideoApp).playbackClient.onControllerDisconnected(controller)
                    if (mediaController === controller) mediaController = null
                }
            })
            .buildAsync().also { future ->
            future.addListener({
                val controller = runCatching { future.get() }.getOrNull()
                if (controller == null) return@addListener
                if (isFinishing || isDestroyed) {
                    controller.release()
                } else {
                    mediaController = controller
                    (application as RvhVideoApp).playbackClient.bind(controller)
                }
            }, ContextCompat.getMainExecutor(this))
        }

        val dedicationWallpaperUri = AppSettings(this@MainActivity).wallpaperUri
        setContent {
            RvhVideoTheme(themeMode = AppSettings(this@MainActivity).themeMode) {
                var showDedication by remember { mutableStateOf(true) }
                if (showDedication) {
                    com.rvh.video.ui.splash.DedicationScreen(
                        backgroundUri = dedicationWallpaperUri,
                        onFinished = { showDedication = false }
                    )
                } else {
                    val appContent: @Composable () -> Unit = {
                        RvhApp(
                            isInPip = isInPip,
                            openPlaybackFromSystem = openPlaybackFromSystem,
                            externalVideoUri = externalVideoUri,
                            onExternalVideoOpened = { externalVideoUri = null },
                            onPlaybackOpened = { openPlaybackFromSystem = false },
                            onThemeChanged = { recreate() },
                        )
                    }
                    // A document/video provider can grant access to one incoming URI
                    // even when the user has not granted broad library access. Do not
                    // block that explicit Open with request behind the library gate.
                    if (externalVideoUri != null) appContent() else MediaPermissionGate(appContent)
                }
            }
        }
    }

    /**
     * Android doesn't always default a window to the display's maximum
     * refresh rate — some devices/OEM skins start at 60Hz and only switch
     * up when an app explicitly requests it. Activity.getDisplay() is used
     * on API 30+; Android 8/9 use WindowManager.defaultDisplay instead.
     * This alone won't fix jank caused by heavy per-frame work, but it
     * removes the separate possibility that the display itself was capped
     * below what the hardware supports.
     */
    @Suppress("DEPRECATION")
    private fun requestHighestRefreshRate() {
        val targetDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            windowManager.defaultDisplay
        }
        val bestMode = targetDisplay?.supportedModes?.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = bestMode.modeId
        }
    }

    /**
     * Android 8.0 through Android 11 (API 26-30) have no auto-enter-PiP
     * mechanism, so the explicit trigger is needed when the user leaves.
     * API 31+ uses PipController.configureAutoEnter instead.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val autoFloatingPlayEnabled = com.rvh.video.data.local.AppSettings(this).autoFloatingPlayEnabled
        if (PipController.isPreAutoEnterOs() && videoPlayerIsForeground && autoFloatingPlayEnabled) {
            // Guarded by videoPlayerIsForeground so leaving from non-player screens/
            // Movies never triggers PiP with the wrong (or no) content,
            // and by the setting so this respects the Profile toggle same
            // as the API 31+ path in MusicVideoPlayerScreen.
            PipController.enterManually(this)
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.action == ACTION_OPEN_PLAYBACK) {
            openPlaybackFromSystem = true
        }
        extractExternalVideoUri(intent)?.let { externalVideoUri = it }
    }

    private fun extractExternalVideoUri(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val mimeType = intent.type ?: contentResolver.getType(uri)
        val extension = uri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.lowercase()
            .orEmpty()
        val knownVideoExtension = extension in setOf(
            "mp4", "m4v", "mkv", "webm", "3gp", "3g2", "mov", "avi", "ts", "m2ts", "mpeg", "mpg", "wmv", "flv"
        )
        val isVideo = mimeType?.startsWith("video/", ignoreCase = true) == true ||
            (mimeType.isNullOrBlank() || mimeType == "application/octet-stream") && knownVideoExtension
        if (!isVideo) return null

        // Keep a durable grant when the provider explicitly offered one. Many
        // file managers provide only a temporary read grant; that remains valid
        // for this activity and is intentionally not treated as an error.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT &&
            intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0 &&
            intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
        ) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        return uri.toString()
    }

    override fun onDestroy() {
        videoPlayerIsForeground = false
        mediaController?.release()
        mediaController = null
        (application as RvhVideoApp).playbackClient.unbind()
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }

    companion object {
        const val ACTION_OPEN_PLAYBACK = "com.rvh.video.action.OPEN_PLAYBACK"

        /** Set by RvhApp; read from onUserLeaveHint. A plain top-level var is enough for a single-Activity app. */
        var videoPlayerIsForeground: Boolean = false
    }
}

private enum class Route { Home, Search, Shorts, Movies, MoviePlayer, Music, MusicPlayer, Collections, MediaDetails, Profile, Support, Folder }

@Composable
private fun GlobalMiniPlayerHost(
    route: Route,
    isInPip: Boolean,
    playbackClient: com.rvh.video.player.PlaybackClient,
    autoFloatingPlayEnabled: Boolean,
    musicQueue: List<LocalVideoEntity>,
    movies: List<LocalVideoEntity>,
    musicViewModel: MusicViewModel,
    onExpandMovie: (String) -> Unit,
    onExpandMusic: () -> Unit,
) {
    val playbackState by playbackClient.state.collectAsStateWithLifecycle()
    val activeUri = playbackState.uri
    val activeMusic = activeUri?.let { uri -> musicQueue.find { it.uri == uri } }
    val activeMovie = activeUri?.let { uri -> movies.find { it.uri == uri } }
    val activeMedia = activeMusic ?: activeMovie
    val isMusic = activeMusic != null
    if (activeMedia != null && autoFloatingPlayEnabled && !isInPip &&
        route != Route.MusicPlayer && route != Route.MoviePlayer
    ) {
        GlobalMiniPlayer(
            media = activeMedia,
            playbackClient = playbackClient,
            isMusic = isMusic,
            onPlayPause = {
                if (playbackState.isPlaying) playbackClient.pause() else playbackClient.resume()
            },
            onNext = { musicViewModel.playNext() },
            onPrevious = { musicViewModel.playPrevious() },
            onExpand = {
                if (isMusic) onExpandMusic() else onExpandMovie(activeMedia.uri)
            },
            onDismiss = {
                playbackClient.stopAndClear()
                if (isMusic) musicViewModel.stopAndClearQueue()
            },
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun RvhApp(
    isInPip: Boolean,
    openPlaybackFromSystem: Boolean,
    externalVideoUri: String?,
    onExternalVideoOpened: () -> Unit,
    onPlaybackOpened: () -> Unit,
    onThemeChanged: () -> Unit,
) {
    var route by remember { mutableStateOf(Route.Home) }
    val routeStack = remember { mutableStateOf<List<Route>>(emptyList()) }
    fun navigateTo(target: Route) {
        if (target == route) return
        routeStack.value = routeStack.value + route
        route = target
    }
    fun goBack() {
        val stack = routeStack.value
        if (stack.isNotEmpty()) {
            route = stack.last()
            routeStack.value = stack.dropLast(1)
        } else if (route != Route.Home) {
            route = Route.Home
        }
    }
    BackHandler(enabled = route != Route.Home) { goBack() }
    var openMovieUri by remember { mutableStateOf<String?>(null) }
    var externalMovie by remember { mutableStateOf<LocalVideoEntity?>(null) }
    var openShortUri by remember { mutableStateOf<String?>(null) }
    var openFolderName by remember { mutableStateOf<String?>(null) }
    var showFloatingMiniPlayer by remember { mutableStateOf(false) }
    var collectionTarget by remember { mutableStateOf<LocalVideoEntity?>(null) }
    var detailsUri by remember { mutableStateOf<String?>(null) }
    var raceControlTitle by remember { mutableStateOf<String?>(null) }
    var showRaceControl by remember { mutableStateOf(false) }

    LaunchedEffect(showRaceControl) {
        if (showRaceControl) {
            kotlinx.coroutines.delay(1100)
            showRaceControl = false
        }
    }

    val context = LocalContext.current
    val application = context.applicationContext as Application
    val settings = remember { AppSettings(application) }
    val externalVideoRepository = remember(application) {
        val database = RvhDatabase.get(application)
        VideoRepository(database.localVideoDao(), database.collectionDao(), database.playbackHistoryDao())
    }
    val playbackClient = (application as RvhVideoApp).playbackClient
    var autoFloatingPlayEnabled by remember { mutableStateOf(settings.autoFloatingPlayEnabled) }
    var appWallpaperUri by remember { mutableStateOf(settings.wallpaperUri) }

    // Hoisted above the per-screen composables so the shared playback client
    // and its observers survive navigation between playback surfaces.
    val homeViewModel: HomeViewModel = viewModel(factory = RvhViewModelFactory(application))
    // Starts the app-scoped playback-history observer; its state is surfaced through HomeViewModel.
    viewModel<PlaybackHistoryViewModel>(factory = RvhViewModelFactory(application))
    val moviesViewModel: MoviesViewModel = viewModel(factory = RvhViewModelFactory(application))
    val musicViewModel: MusicViewModel = viewModel(factory = RvhViewModelFactory(application))
    val collectionsViewModel: CollectionsViewModel = viewModel(factory = RvhViewModelFactory(application))
    val detailsViewModel: MediaDetailsViewModel = viewModel(factory = RvhViewModelFactory(application))
    val searchViewModel: SearchViewModel = viewModel(factory = RvhViewModelFactory(application))
    val shortsViewModel: ShortsViewModel = viewModel(factory = RvhViewModelFactory(application))
    LaunchedEffect(detailsUri) { detailsViewModel.load(detailsUri) }
    val detailsVideo by detailsViewModel.video.collectAsStateWithLifecycle()
    val movies by moviesViewModel.movies.collectAsStateWithLifecycle()

    val musicQueue by musicViewModel.queue.collectAsStateWithLifecycle()
    val musicCurrentIndex by musicViewModel.currentIndex.collectAsStateWithLifecycle()
    val musicIsPlaying by musicViewModel.isPlaying.collectAsStateWithLifecycle()
    val currentTrack = musicCurrentIndex?.let { musicQueue.getOrNull(it) }
    val playbackConnected by playbackClient.isConnected.collectAsStateWithLifecycle()

    // Resolve ACTION_VIEW against the existing library first (manual category
    // overrides win). Unindexed files are classified from their own metadata
    // and represented transiently; opening them never inserts a Room row.
    LaunchedEffect(externalVideoUri, playbackConnected) {
        val uri = externalVideoUri ?: return@LaunchedEffect
        if (!playbackConnected) return@LaunchedEffect
        val resolution = withContext(Dispatchers.IO) {
            ExternalVideoResolver.resolve(context, uri) { externalVideoRepository.getByUri(it) }
        }
        when (resolution.category) {
            VideoCategory.SHORT -> {
                shortsViewModel.setExternalShort(resolution.video)
                openShortUri = uri
                route = Route.Shorts
            }
            VideoCategory.MUSIC_VIDEO -> {
                musicViewModel.playExternal(resolution.video)
                route = Route.MusicPlayer
            }
            VideoCategory.MOVIE -> {
                externalMovie = resolution.video.takeUnless { resolution.fromLibrary }
                openMovieUri = uri
                playbackClient.play(uri)
                route = Route.MoviePlayer
            }
        }
        routeStack.value = emptyList()
        onExternalVideoOpened()
    }

    // A notification/media-control tap is explicitly asking to return to the
    // active playback context. Wait until the library snapshot is available,
    // then route to the correct full player without starting a second playback
    // session—the MediaSession already owns the active item.
    LaunchedEffect(openPlaybackFromSystem, playbackConnected, movies, musicQueue) {
        if (!openPlaybackFromSystem || !playbackConnected) return@LaunchedEffect
        val uri = playbackClient.currentUri() ?: return@LaunchedEffect
        when {
            musicQueue.any { it.uri == uri } -> {
                val index = musicQueue.indexOfFirst { it.uri == uri }
                if (index >= 0) {
                    musicViewModel.selectExistingPlayback(index)
                    route = Route.MusicPlayer
                    onPlaybackOpened()
                }
            }
            movies.any { it.uri == uri } -> {
                openMovieUri = uri
                route = Route.MoviePlayer
                onPlaybackOpened()
            }
        }
    }

    // Real OS PiP (for when the user actually leaves the app) should stay
    // available whether the full player or the in-app floating mini
    // player is what's currently showing the video — both count as
    // "there's a live video surface that could sensibly become a PiP
    // window if you background the app."
    MainActivity.videoPlayerIsForeground =
        route == Route.MusicPlayer || route == Route.MoviePlayer

    // Closing the floating mini player, or opening the full player again,
    // both need to turn it off — simplest to just always clear it whenever
    // the full player becomes the active route, rather than remembering
    // to reset the flag at every call site that could lead there.
    LaunchedEffect(route) {
        if (route == Route.MusicPlayer) showFloatingMiniPlayer = false
    }

    // "Auto floating play" governs whether Music Videos is allowed to keep
    // running once you leave its screens at all — off means it stops the
    // moment you navigate to a different tab (matching the toggle's
    // meaning: no floating/background playback), on means it keeps going
    // with the global mini-bar below picking up wherever you land. This is
    // also what fixes the earlier bug where a track kept playing silently
    // with literally no visible control once you switched to Shorts.
    LaunchedEffect(route) {
        val leavingMusicEntirely = route != Route.Music && route != Route.MusicPlayer
        if (leavingMusicEntirely && !settings.autoFloatingPlayEnabled) {
            musicViewModel.playbackClient.pause()
            showFloatingMiniPlayer = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // The cinematic hero image belongs to the app shell, not the dedicated
        // players. Full-screen Movie/Music playback gets a clean video surface.
        if (route != Route.MoviePlayer && route != Route.MusicPlayer && route != Route.Shorts) {
            if (appWallpaperUri != null) {
                coil.compose.AsyncImage(
                    model = android.net.Uri.parse(appWallpaperUri),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.86f
                )
            } else {
                Image(
                    painter = androidx.compose.ui.res.painterResource(com.rvh.video.R.drawable.rvh_hero_car),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.86f
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.56f),
                        0.48f to Color.Black.copy(alpha = 0.30f),
                        1f to Color.Black.copy(alpha = 0.58f)
                    )
                )
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        if (initialState.isPlaybackSurface() || targetState.isPlaybackSurface()) {
                            fadeIn(animationSpec = tween(0)) togetherWith
                                fadeOut(animationSpec = tween(0))
                        } else {
                            fadeIn(animationSpec = tween(150)) togetherWith
                                fadeOut(animationSpec = tween(110))
                        }
                    },
                    label = "rvh_screen_transition",
                ) { targetRoute ->
                when (targetRoute) {
                    Route.Home -> HomeScreen(
                        viewModel = homeViewModel,
                        onOpenMedia = { video, sourceVideos ->
                            when (video.effectiveCategory) {
                                com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                    val index = musicQueue.indexOfFirst { it.uri == video.uri }
                                    if (index >= 0) { musicViewModel.playAt(index); navigateTo(Route.MusicPlayer) } else navigateTo(Route.Music)
                                }
                                com.rvh.video.data.model.VideoCategory.MOVIE -> { openMovieUri = video.uri; navigateTo(Route.MoviePlayer) }
                                com.rvh.video.data.model.VideoCategory.SHORT -> {
                                    shortsViewModel.openSourceQueue(sourceVideos, video)
                                    openShortUri = video.uri
                                    navigateTo(Route.Shorts)
                                }
                            }
                        },
                        onOpenMovies = { navigateTo(Route.Movies) },
                        onOpenMusic = { navigateTo(Route.Music) },
                        onOpenShorts = { openShortUri = null; navigateTo(Route.Shorts) },
                        onOpenCollections = { navigateTo(Route.Collections) },
                        onOpenSearch = { navigateTo(Route.Search) },
                        onOpenSettings = { navigateTo(Route.Profile) },
                        onOpenFolder = { folder -> openFolderName = folder; navigateTo(Route.Folder) },
                        onToggleFavorite = { video -> homeViewModel.toggleFavorite(video.uri, !video.isFavorite) },
                    )

                    Route.Search -> SearchScreen(
                        viewModel = searchViewModel,
                        onBack = { goBack() },
                        onOpenMedia = { video ->
                            when (video.effectiveCategory) {
                                com.rvh.video.data.model.VideoCategory.MOVIE -> { openMovieUri = video.uri; navigateTo(Route.MoviePlayer) }
                                com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                    val index = musicQueue.indexOfFirst { it.uri == video.uri }
                                    if (index >= 0) { musicViewModel.playAt(index); navigateTo(Route.MusicPlayer) } else navigateTo(Route.Music)
                                }
                                com.rvh.video.data.model.VideoCategory.SHORT -> {
                                        shortsViewModel.openRequestedShort(video)
                                        openShortUri = video.uri
                                        navigateTo(Route.Shorts)
                                    }
                            }
                        },
                        onToggleFavorite = { video -> searchViewModel.toggleFavorite(video.uri, !video.isFavorite) },
                        onToggleWatchLater = { video -> searchViewModel.toggleWatchLater(video.uri, !video.isWatchLater) },
                        onAddToCollection = { video -> collectionTarget = video },
                        onOpenDetails = { video -> detailsUri = video.uri; navigateTo(Route.MediaDetails) },
                        onRecategorize = { video, category -> searchViewModel.recategorize(video.uri, category) },
                    )

                    Route.Shorts -> ShortsScreen(
                        initialVideoUri = openShortUri,
                        viewModel = shortsViewModel,
                        onAddToCollection = { collectionTarget = it },
                        onToggleWatchLater = { uri, value -> shortsViewModel.toggleWatchLater(uri, value) },
                        onOpenDetails = { detailsUri = it; navigateTo(Route.MediaDetails) },
                        onInitialVideoOpened = { openShortUri = null }
                    )

                    Route.Movies -> MoviesScreen(
                        viewModel = moviesViewModel,
                        onOpenMovie = { uri, _ ->
                            openMovieUri = uri
                            navigateTo(Route.MoviePlayer)
                        },
                        onPlaySeriesQueue = { uris, resumeMs ->
                            if (uris.isNotEmpty()) {
                                val firstUri = uris.first()
                                playbackClient.playQueue(
                                    uris = uris,
                                    startIndex = 0,
                                    startPositionMs = resumeMs,
                                    shuffle = false,
                                    repeatOne = false,
                                    autoAdvance = true,
                                )
                                openMovieUri = firstUri
                                navigateTo(Route.MoviePlayer)
                            }
                        },
                        onToggleFavorite = { uri, favorite -> moviesViewModel.toggleFavorite(uri, favorite) },
                        onAddToCollection = { collectionTarget = it },
                        onToggleWatchLater = { uri, value -> moviesViewModel.toggleWatchLater(uri, value) },
                        onOpenDetails = { detailsUri = it; navigateTo(Route.MediaDetails) }
                    )

                    Route.MoviePlayer -> openMovieUri?.let { uri ->
                        val movie = movies.find { it.uri == uri }
                        val external = externalMovie?.takeIf { it.uri == uri }
                        MoviePlayerScreen(
                            uri = uri,
                            resumePositionMs = movie?.resumePositionMs ?: 0L,
                            onSavePosition = { positionMs -> moviesViewModel.saveResumePosition(uri, positionMs) },
                            onBack = {
                                raceControlTitle = movie?.displayName?.substringBeforeLast('.') ?: "RVH Media"
                                showRaceControl = true
                                goBack()
                            },
                            mediaTitle = (movie ?: external)?.displayName?.substringBeforeLast('.') ?: "RVH Media",
                            isInPip = isInPip,
                        )
                    }

                    Route.Music -> MusicScreen(
                        viewModel = musicViewModel,
                        onOpenFullPlayer = { navigateTo(Route.MusicPlayer) },
                        onAddToCollection = { collectionTarget = it },
                        onToggleWatchLater = { uri, value -> musicViewModel.toggleWatchLater(uri, value) },
                        onOpenDetails = { detailsUri = it; navigateTo(Route.MediaDetails) },
                    )

                    Route.MediaDetails -> MediaDetailsScreen(
                        video = detailsVideo,
                        onBack = { goBack() },
                        onPlay = {
                            val video = detailsVideo
                            if (video != null) when (video.effectiveCategory) {
                                com.rvh.video.data.model.VideoCategory.MOVIE -> { openMovieUri = video.uri; navigateTo(Route.MoviePlayer) }
                                com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                    val index = musicQueue.indexOfFirst { it.uri == video.uri }
                                    if (index >= 0) { musicViewModel.playAt(index); navigateTo(Route.MusicPlayer) } else navigateTo(Route.Music)
                                }
                                com.rvh.video.data.model.VideoCategory.SHORT -> {
                                        shortsViewModel.openRequestedShort(video)
                                        openShortUri = video.uri
                                        navigateTo(Route.Shorts)
                                    }
                            }
                        },
                        onToggleFavorite = { detailsViewModel.toggleFavorite() },
                        onToggleWatchLater = { detailsViewModel.toggleWatchLater() },
                        onMoveTo = { detailsViewModel.moveTo(it) },
                        onResetCategory = { detailsViewModel.resetCategory() },
                    )

                    Route.Collections -> CollectionsScreen(
                        viewModel = collectionsViewModel,
                        onOpenMedia = { video, sourceVideos ->
                            when (video.effectiveCategory) {
                                com.rvh.video.data.model.VideoCategory.MOVIE -> { openMovieUri = video.uri; navigateTo(Route.MoviePlayer) }
                                com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                    val index = musicQueue.indexOfFirst { it.uri == video.uri }
                                    if (index >= 0) { musicViewModel.playAt(index); navigateTo(Route.MusicPlayer) } else navigateTo(Route.Music)
                                }
                                com.rvh.video.data.model.VideoCategory.SHORT -> {
                                        shortsViewModel.openSourceQueue(sourceVideos, video)
                                        openShortUri = video.uri
                                        navigateTo(Route.Shorts)
                                    }
                            }
                        },
                        onPlayCollection = { videos ->
                            if (videos.isNotEmpty()) {
                                val start = videos.first()
                                if (start.effectiveCategory != com.rvh.video.data.model.VideoCategory.SHORT) {
                                    val uris = videos.map(LocalVideoEntity::uri)
                                    playbackClient.playQueue(
                                        uris = uris,
                                        startIndex = 0,
                                        startPositionMs = playbackClient.savedPositionFor(start.uri),
                                        autoAdvance = true,
                                    )
                                }
                                when (start.effectiveCategory) {
                                    com.rvh.video.data.model.VideoCategory.MOVIE -> {
                                        openMovieUri = start.uri
                                        navigateTo(Route.MoviePlayer)
                                    }
                                    com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                        val index = musicQueue.indexOfFirst { it.uri == start.uri }
                                        if (index >= 0) {
                                            musicViewModel.selectExistingPlayback(index)
                                            navigateTo(Route.MusicPlayer)
                                        } else {
                                            navigateTo(Route.Music)
                                        }
                                    }
                                    com.rvh.video.data.model.VideoCategory.SHORT -> {
                                        // A collection's first Short is an explicit user
                                        // selection, not a random feed destination.
                                        shortsViewModel.openSourceQueue(videos, start)
                                        openShortUri = start.uri
                                        navigateTo(Route.Shorts)
                                    }
                                }
                            }
                        }
                    )

                    Route.MusicPlayer -> MusicVideoPlayerScreen(
                        viewModel = musicViewModel,
                        isInPip = isInPip,
                        onMinimize = {
                            // Normal Back exits the full music player. Do not leave the
                            // shared MediaSession playing invisibly behind the library.
                            // The explicit floating-player action below is the only path
                            // that intentionally keeps playback alive after leaving.
                            musicViewModel.playbackClient.stopAndClear()
                            showFloatingMiniPlayer = false
                            goBack()
                        },
                        onRequestFloatingPlayer = {
                            showFloatingMiniPlayer = true
                            goBack()
                        },
                    )

                    Route.Profile -> ProfileScreen(
                        onThemeChanged = onThemeChanged,
                        onAutoFloatingPlayChanged = { enabled ->
                            autoFloatingPlayEnabled = enabled
                            if (!enabled) {
                                playbackClient.pause()
                                showFloatingMiniPlayer = false
                            }
                        },
                        onOpenSupport = { navigateTo(Route.Support) },
                        onWallpaperChanged = { appWallpaperUri = it },
                    )

                    Route.Support -> SupportAndFeedbackScreen(onBack = { goBack() })

                    Route.Folder -> openFolderName?.let { folder ->
                        FolderScreen(
                            folder = folder,
                            viewModel = homeViewModel,
                            onBack = { goBack() },
                            onOpenMedia = { video, sourceVideos ->
                                when (video.effectiveCategory) {
                                    com.rvh.video.data.model.VideoCategory.MOVIE -> { openMovieUri = video.uri; navigateTo(Route.MoviePlayer) }
                                    com.rvh.video.data.model.VideoCategory.MUSIC_VIDEO -> {
                                        val index = musicQueue.indexOfFirst { it.uri == video.uri }
                                        if (index >= 0) { musicViewModel.playAt(index); navigateTo(Route.MusicPlayer) } else navigateTo(Route.Music)
                                    }
                                    com.rvh.video.data.model.VideoCategory.SHORT -> {
                                        shortsViewModel.openSourceQueue(sourceVideos, video)
                                        openShortUri = video.uri
                                        navigateTo(Route.Shorts)
                                    }
                                }
                            }
                        )
                    }
                }
                }
            }

            // Keep the one-second player ticker isolated to this small subtree.
            // The navigation tree no longer recomposes every second just because
            // playback position/state changed.
            GlobalMiniPlayerHost(
                route = route,
                isInPip = isInPip,
                playbackClient = playbackClient,
                autoFloatingPlayEnabled = autoFloatingPlayEnabled,
                musicQueue = musicQueue,
                movies = movies,
                musicViewModel = musicViewModel,
                onExpandMovie = { uri -> openMovieUri = uri; route = Route.MoviePlayer },
                onExpandMusic = { route = Route.MusicPlayer },
            )

        }

        // Overlays the ENTIRE screen (siblings to the Column above, not
        // confined to a slot inside it) so it can actually float over
        // whatever's underneath and be dragged anywhere, rather than
        // being pinned to one spot in the layout flow.
        if (showFloatingMiniPlayer && currentTrack != null && !isInPip) {
            FloatingMiniVideoPlayer(
                playbackClient = musicViewModel.playbackClient,
                onExpand = { navigateTo(Route.MusicPlayer) },
                onClose = {
                    showFloatingMiniPlayer = false
                    musicViewModel.stopAndClearQueue()
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 24.dp, end = 16.dp) // clears the bottom nav by default
            )
        }

        if (showRaceControl) {
            RaceControlToast(
                title = raceControlTitle ?: "RVH Media",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 54.dp, end = 14.dp)
            )
        }

        collectionTarget?.let { video ->
            CollectionPickerDialog(
                video = video,
                viewModel = collectionsViewModel,
                onDismiss = { collectionTarget = null }
            )
        }
    }
}


@Composable
private fun RaceControlToast(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .glassSurface(shape = RoundedCornerShape(16.dp), blurRadius = 18.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(28.dp)
                .background(Color.White, RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(1.dp)) {
            Text("RACE CONTROL", style = RvhType.Meta, color = Color.White)
            Text("SESSION SAVED", style = RvhType.Meta, color = TextSecondary)
            Text(title, style = RvhType.Body, color = Color.White, maxLines = 1)
        }
    }
}


private fun Route.isPlaybackSurface(): Boolean =
    this == Route.MoviePlayer || this == Route.MusicPlayer || this == Route.Shorts
