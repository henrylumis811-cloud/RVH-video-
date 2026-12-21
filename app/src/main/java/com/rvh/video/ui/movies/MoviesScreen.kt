package com.rvh.video.ui.movies
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rvh.video.ui.components.rememberRvhThumbnailModel
import com.rvh.video.ui.components.RvhArtworkLoading
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.RvhViewModelFactory
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.TextSecondary
import com.rvh.video.ui.theme.MovieAccent
import com.rvh.video.ui.theme.glassSurface
import com.rvh.video.ui.components.RvhEmptyState
import com.rvh.video.ui.components.RvhDropdownMenu

/** Completion-aware progress for one local episode; incomplete history contributes its saved position. */

@Composable
fun MoviesScreen(
    viewModel: MoviesViewModel = viewModel(
        factory = RvhViewModelFactory(LocalContext.current.applicationContext as android.app.Application)
    ),
    onOpenMovie: (uri: String, resumeMs: Long) -> Unit,
    onPlaySeriesQueue: (uris: List<String>, startPositionMs: Long) -> Unit = { _, _ -> },
    onToggleFavorite: (String, Boolean) -> Unit,
    onAddToCollection: (LocalVideoEntity) -> Unit = {},
    onToggleWatchLater: (String, Boolean) -> Unit = { _, _ -> },
    onOpenDetails: (String) -> Unit = {},
) {
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val movies = libraryState.allMovies
    val filtered = libraryState.filteredMovies
    val inProgress = libraryState.inProgress
    val strategyMovie = libraryState.strategyMovie
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    var sortExpanded by remember { mutableStateOf(false) }
    var displayExpanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var focusMode by remember { mutableStateOf(false) }
    var seriesView by remember { mutableStateOf(false) }
    val expandedSeries = remember { mutableStateMapOf<String, Boolean>() }
    val expandedSeasons = remember { mutableStateMapOf<String, Boolean>() }
    var showGarageIntelligence by remember { mutableStateOf(false) }
    val appContext = LocalContext.current.applicationContext
    val appSettings = remember(appContext) { com.rvh.video.data.local.AppSettings(appContext) }
    val seriesTitleOverrides = remember(appContext, movies) { mutableStateMapOf<String, String>().apply { putAll(appSettings.resolveSeriesTitleOverrides(movies)) } }
    // Classify against the complete movie library, not the current search/filter
    // result. Otherwise searching for one episode could make a real series collapse
    // into a one-file candidate and leak that episode into the Movies tab.
    var editingSeries by remember { mutableStateOf<SeriesGroup?>(null) }
    var editedSeriesTitle by remember { mutableStateOf("") }
    var editingSeriesUris by remember { mutableStateOf<List<String>>(emptyList()) }
    val movieGridState = rememberLazyGridState()
    val isScrolling = movieGridState.isScrollInProgress

    // Series identity/grouping is CPU-heavy for large libraries. Keep it out of
    // ordinary scroll recompositions and only rebuild when the library or its
    // explicit title overrides actually change.
    val seriesOverrideSnapshot = seriesTitleOverrides.toMap()
    val allSeriesGroups = remember(movies, seriesOverrideSnapshot) {
        SeriesIntelligence.group(movies, seriesOverrideSnapshot)
    }
    val allSeriesUris = remember(allSeriesGroups) {
        allSeriesGroups.asSequence()
            .flatMap { group -> group.episodes.asSequence() }
            .flatMap { episode -> episode.identityCorrectionUris.asSequence() }
            .toSet()
    }
    val filteredUris = remember(filtered) { filtered.mapTo(mutableSetOf()) { it.uri } }
    val visibleSeriesGroups = remember(allSeriesGroups, filteredUris) {
        allSeriesGroups.mapNotNull { group ->
            val visibleEpisodes = group.episodes.filter { episode ->
                episode.identityCorrectionUris.any(filteredUris::contains)
            }
            visibleEpisodes.takeIf { it.isNotEmpty() }?.let { group.copy(episodes = it) }
        }
    }
    val standaloneMovies = remember(filtered, allSeriesUris) {
        filtered.filterNot { it.uri in allSeriesUris }
    }

    val strategyLabel = when {
        strategyMovie == null -> "GRID EMPTY"
        strategyMovie in inProgress -> "RESUME NEXT"
        strategyMovie.isWatchLater -> "PIT PLAN"
        strategyMovie.isFavorite -> "QUALIFYING PICK"
        else -> "GRID PICK"
    }
    val strategyProgress = if (strategyMovie != null && strategyMovie.durationMs > 0L) {
        (strategyMovie.resumePositionMs.coerceIn(0L, strategyMovie.durationMs) * 100L / strategyMovie.durationMs).toInt()
    } else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Persistent browsing controls follow the Music library's clean structure.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(vertical = 14.dp)) {
                    Text("RVH Video", style = RvhType.ScreenTitle, color = com.rvh.video.ui.theme.TextPrimary)
                    Text(if (seriesView) "SERIES LIBRARY" else "MOVIE LIBRARY", style = RvhType.Meta, color = TextSecondary)
                }
                Box {
                    IconButton(onClick = { sortExpanded = true }) { Icon(Icons.Filled.Sort, "Sort and filter", tint = com.rvh.video.ui.theme.TextPrimary) }
                    RvhDropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                        Text("SORT BY", modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = RvhType.Meta, color = TextSecondary)
                        listOf("newest" to "Recently added", "oldest" to "Oldest first", "name" to "Name", "longest" to "Longest first").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { viewModel.setSortMode(value); sortExpanded = false })
                        }
                        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("FILTER", modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = RvhType.Meta, color = TextSecondary)
                        listOf("all" to "All movies", "resume" to "In progress", "favorites" to "Favorites", "later" to "Watch later").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(if (filter == value) "✓  $label" else label) }, onClick = { filter = value; viewModel.setFilter(value); sortExpanded = false })
                        }
                        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(text = { Text("Garage intelligence") }, onClick = { showGarageIntelligence = true; sortExpanded = false })
                        DropdownMenuItem(text = { Text(if (focusMode) "Exit focus mode" else "Focus mode") }, onClick = { focusMode = !focusMode; sortExpanded = false })
                    }
                }
                Box {
                    IconButton(onClick = { displayExpanded = true }) {
                        Icon(if (displayMode == com.rvh.video.data.local.AppSettings.DISPLAY_GRID) Icons.Filled.ViewModule else Icons.Filled.ViewList, "Choose display layout", tint = com.rvh.video.ui.theme.TextPrimary)
                    }
                    RvhDropdownMenu(expanded = displayExpanded, onDismissRequest = { displayExpanded = false }) {
                        DropdownMenuItem(text = { Text("Grid") }, onClick = { viewModel.setDisplayMode(com.rvh.video.data.local.AppSettings.DISPLAY_GRID); displayExpanded = false })
                        DropdownMenuItem(text = { Text("List") }, onClick = { viewModel.setDisplayMode(com.rvh.video.data.local.AppSettings.DISPLAY_LIST); displayExpanded = false })
                    }
                }
            }

        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            item { FilterChip(selected = !seriesView, onClick = { seriesView = false; query = ""; viewModel.setSearchQuery("") }, label = { Text("Movies") }, leadingIcon = { Icon(Icons.Filled.PlayCircle, null) }) }
            item { FilterChip(selected = seriesView, onClick = { seriesView = true; query = ""; viewModel.setSearchQuery("") }, label = { Text("Series") }, leadingIcon = { Icon(Icons.Filled.AutoAwesome, null) }) }
        }

        Box(
                modifier = Modifier.fillMaxWidth().glassSurface(shape = RoundedCornerShape(12.dp), blurRadius = 12.dp).padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary)
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) Text(if (seriesView) "Search series and episodes…" else "Search movies…", style = RvhType.Body, color = TextSecondary)
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it; viewModel.setSearchQuery(it) },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = ""; viewModel.setSearchQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
        state = movieGridState,
        columns = GridCells.Fixed(
            if (displayMode == com.rvh.video.data.local.AppSettings.DISPLAY_LIST) 1
            else appSettings.movieGridColumns
        ),
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        

        if (focusMode && strategyMovie != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                MediaFocusMode(
                    movie = strategyMovie,
                    actionLabel = towerNextForCommand(strategyLabel, strategyProgress),
                    onPlay = { onOpenMovie(strategyMovie.uri, strategyMovie.resumePositionMs) },
                    onFavorite = { onToggleFavorite(strategyMovie.uri, !strategyMovie.isFavorite) },
                    onWatchLater = { onToggleWatchLater(strategyMovie.uri, !strategyMovie.isWatchLater) },
                    onDetails = { onOpenDetails(strategyMovie.uri) },
                    onExit = { focusMode = false },
                )
            }
        }

        

        

        

        

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    RvhEmptyState(
                        title = if (movies.isEmpty()) "Your movie bay is empty" else "No movies match this view",
                        message = if (movies.isEmpty()) "Add videos to your device library and they'll appear here." else "Try another filter or clear your search.",
                        icon = Icons.Filled.PlayCircle,
                    )
                }
            }
        }

        if (seriesView) {
            visibleSeriesGroups.forEach { series ->
                val seriesTarget = series.nextPlaybackTarget(libraryState.playbackHistory)
                val seriesPlaybackTarget = seriesTarget?.episode
                val isSeriesExpanded = expandedSeries[series.title] ?: false
                val seriesTargetPosition = seriesTarget?.startPositionMs ?: 0L
                item(key = "series-${series.title}", span = { GridItemSpan(maxLineSpan) }, contentType = "series-card") {
                    val artworkEpisode = series.artworkEpisode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = .20f))
                            .clickable { expandedSeries[series.title] = !isSeriesExpanded }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(width = 104.dp, height = 70.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(com.rvh.video.ui.theme.Surface1),
                        ) {
                            if (artworkEpisode != null) SeriesLocalArtwork(
                                video = artworkEpisode.video, landscape = true,
                                allowGeneration = !isScrolling,
                            )
                            else RvhArtworkLoading(Modifier.fillMaxSize())
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(series.title, style = RvhType.CardTitle, color = Color.White,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${series.detectedEpisodeCount} episodes · ${series.seasonCount} ${if (series.seasonCount == 1) "season" else "seasons"}",
                                style = RvhType.Meta, color = TextSecondary, maxLines = 1)
                            if (seriesPlaybackTarget != null) {
                                TextButton(
                                    onClick = {
                                        val queue = series.playbackQueueFrom(
                                            seriesPlaybackTarget, libraryState.playbackHistory,
                                            replayCompleted = seriesTarget?.isReplay == true,
                                        )
                                        onPlaySeriesQueue(queue.map { it.video.uri }, seriesTargetPosition)
                                    },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                                ) {
                                    val action = if (seriesTargetPosition > 0L) "Resume" else "Play"
                                    Text("$action · S${seriesPlaybackTarget.season} E${seriesPlaybackTarget.episode}",
                                        color = MovieAccent, style = RvhType.Meta, maxLines = 1)
                                }
                            }
                        }
                        IconButton(onClick = {
                            editedSeriesTitle = series.title
                            editingSeriesUris = SeriesIntelligence.group(movies, seriesTitleOverrides)
                                .firstOrNull { it.title == series.title }?.episodes?.flatMap { it.identityCorrectionUris }
                                ?: series.episodes.flatMap { it.identityCorrectionUris }
                            editingSeries = series
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename series", tint = TextSecondary)
                        }
                        Icon(if (isSeriesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isSeriesExpanded) "Collapse series" else "Expand series", tint = MovieAccent)
                    }
                }
                if (isSeriesExpanded) {
                    val episodeStatusFilter = "ALL"
                    val visibleSeasons = series.seasons.map { season ->
                        val matchingEpisodes = season.episodes.filter { episode ->
                            val history = libraryState.playbackHistory[episode.video.uri]
                            val statusMatches = episodeMatchesWatchStatus(episode, history, episodeStatusFilter)
                            statusMatches
                        }
                        season to matchingEpisodes
                    }.filter { (_, matchingEpisodes) -> matchingEpisodes.isNotEmpty() }
                    if (visibleSeasons.isEmpty()) {
                        item(key = "series-episode-search-empty-${series.title}", span = { GridItemSpan(maxLineSpan) }) {
                            Text("NO EPISODES FOUND", style = RvhType.Meta, color = TextSecondary,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp))
                        }
                    }
                    visibleSeasons.forEach { (season, visibleSeasonEpisodes) ->
                    val seasonKey = "${series.title.lowercase()}-${season.number}"
                    val isExpanded = expandedSeasons[seasonKey] ?: false
                    item(key = "season-$seasonKey", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { expandedSeasons[seasonKey] = !isExpanded }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null, tint = MovieAccent)
                            Text("Season ${season.number}", style = RvhType.CardTitle,
                                color = com.rvh.video.ui.theme.TextPrimary, modifier = Modifier.weight(1f))
                            Text("${visibleSeasonEpisodes.size} episodes", style = RvhType.Meta, color = TextSecondary)
                        }
                    }
                    if (isExpanded) {
                        items(visibleSeasonEpisodes, key = { it.video.uri }, span = { GridItemSpan(maxLineSpan) }, contentType = { "series-episode" }) { episode ->
                            val video = episode.video
                            val historyEntry = libraryState.playbackHistory[video.uri]
                            val episodeStatus = when {
                                isEpisodeCompleted(episode, historyEntry) -> "WATCHED"
                                episodeResumePosition(episode, historyEntry) > 0L -> "IN PROGRESS"
                                historyEntry != null -> "PLAYED BEFORE"
                                else -> "NOT WATCHED"
                            }
                            val episodeResumeMs = episodeResumePosition(episode, historyEntry)
                            MovieListCard(
                                movie = video,
                                onClick = {
                                    val queue = series.playbackQueueFrom(episode, libraryState.playbackHistory)
                                    onPlaySeriesQueue(queue.map { it.video.uri }, episodeResumeMs)
                                },
                                onRecategorize = { viewModel.recategorize(video.uri, it) },
                                onToggleFavorite = { onToggleFavorite(video.uri, !video.isFavorite) },
                                onAddToCollection = { onAddToCollection(video) },
                                isWatchLater = video.isWatchLater,
                                onToggleWatchLater = { onToggleWatchLater(video.uri, !video.isWatchLater) },
                                onDetails = { onOpenDetails(video.uri) },
                                episodeStatus = episodeStatus,
                                titleOverride = episode.episodeTitle,
                                episodeLabel = buildString {
                                    append("S${episode.season.toString().padStart(2, '0')}  •  E${episode.episode.toString().padStart(2, '0')}")
                                    episode.episodeEnd?.let { append("–E${it.toString().padStart(2, '0')}") }
                                    episode.partNumber?.let { append("  •  PART $it") }
                                    if (episode.equivalentCopyCount > 1) {
                                        append("  •  ${episode.equivalentCopyCount} LOCAL COPIES · BEST SELECTED")
                                    }
                                    if (episode.conflictingTitles.isNotEmpty()) {
                                        append("  •  TITLE MISMATCH · ")
                                        append(episode.conflictingTitles.joinToString(" / "))
                                    }
                                    if (episode.conflictingSeriesTitles.isNotEmpty()) {
                                        append("  •  SERIES FOLDER MISMATCH · ")
                                        append(episode.conflictingSeriesTitles.joinToString(" / "))
                                    }
                                },
                            )
                        }
                    }
                    }
                }
            }
        } else {
            if (standaloneMovies.isEmpty() && filtered.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    RvhEmptyState(
                        title = "No standalone movies",
                        message = "Your matching videos are grouped in Series.",
                        icon = Icons.Filled.PlayCircle,
                    )
                }
            }
            items(standaloneMovies, key = { it.uri }, contentType = { "movie" }) { movie ->
                if (displayMode == com.rvh.video.data.local.AppSettings.DISPLAY_LIST) {
                    MovieListCard(
                        movie = movie,
                        onClick = { onOpenMovie(movie.uri, movie.resumePositionMs) },
                        onRecategorize = { viewModel.recategorize(movie.uri, it) },
                        onToggleFavorite = { onToggleFavorite(movie.uri, !movie.isFavorite) },
                        onAddToCollection = { onAddToCollection(movie) },
                        isWatchLater = movie.isWatchLater,
                        onToggleWatchLater = { onToggleWatchLater(movie.uri, !movie.isWatchLater) },
                        onDetails = { onOpenDetails(movie.uri) },
                    )
                } else {
                    MovieGridCard(
                        movie = movie,
                        onClick = { onOpenMovie(movie.uri, movie.resumePositionMs) },
                        onRecategorize = { viewModel.recategorize(movie.uri, it) },
                        onToggleFavorite = { onToggleFavorite(movie.uri, !movie.isFavorite) },
                        onAddToCollection = { onAddToCollection(movie) },
                        isWatchLater = movie.isWatchLater,
                        onToggleWatchLater = { onToggleWatchLater(movie.uri, !movie.isWatchLater) },
                        onDetails = { onOpenDetails(movie.uri) },
                        performanceMode = isScrolling,
                    )
                }
            }
        }
        }
    }
    if (showGarageIntelligence) {
        Dialog(onDismissRequest = { showGarageIntelligence = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .glassSurface(shape = RoundedCornerShape(22.dp), blurRadius = 18.dp, tint = Color(0xE60B0C0E))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MovieAccent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GARAGE INTELLIGENCE", style = RvhType.Meta, color = MovieAccent)
                        Text("LIVE COMMAND CENTER", style = RvhType.Body, color = Color.White)
                    }
                    IconButton(onClick = { showGarageIntelligence = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 570.dp)) {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        item {
                            val fleetProgress = libraryState.fleetProgress
                            val leadVehicle = inProgress.maxByOrNull { it.resumePositionMs.toDouble() / it.durationMs.coerceAtLeast(1L) }
                            Column(
                                modifier = Modifier.fillMaxWidth().glassSurface(shape = RoundedCornerShape(16.dp), blurRadius = 14.dp).padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("LIVE INTELLIGENCE", style = RvhType.Meta, color = Color.White, modifier = Modifier.weight(1f))
                                    Text("FLEET $fleetProgress%", style = RvhType.Meta, color = TextSecondary)
                                }
                                Text(
                                    if (leadVehicle != null) "ACTIVE  •  ${leadVehicle.displayName.substringBeforeLast('.')}" else "STANDBY  •  No active sessions",
                                    style = RvhType.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                LinearProgressIndicator(progress = { fleetProgress.coerceIn(0, 100) / 100f }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        if (strategyMovie != null) {
                            item {
                                MediaCommandCenter(
                                    movie = strategyMovie, mode = strategyLabel, progressPercent = strategyProgress,
                                    onPlay = { onOpenMovie(strategyMovie.uri, strategyMovie.resumePositionMs) },
                                    onFavorite = { onToggleFavorite(strategyMovie.uri, !strategyMovie.isFavorite) },
                                    onWatchLater = { onToggleWatchLater(strategyMovie.uri, !strategyMovie.isWatchLater) },
                                    onDetails = { onOpenDetails(strategyMovie.uri) }, onFocus = { focusMode = true; showGarageIntelligence = false },
                                )
                            }
                        }
                        val smartQueue = libraryState.smartQueue
                        if (smartQueue.isNotEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().glassSurface(shape = RoundedCornerShape(16.dp), blurRadius = 14.dp).padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("NEXT UP", style = RvhType.Meta, color = Color.White, modifier = Modifier.weight(1f))
                                        Text("${smartQueue.size} READY", style = RvhType.Meta, color = TextSecondary)
                                    }
                                    smartQueue.forEach { movie ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable { showGarageIntelligence = false; onOpenMovie(movie.uri, movie.resumePositionMs) }
                                                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(movie.displayName.substringBeforeLast('.'), style = RvhType.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(when { movie.resumePositionMs > 0L -> "RESUME"; movie.isWatchLater -> "WATCH LATER"; movie.isFavorite -> "FAVORITE"; else -> "FRESH" }, style = RvhType.Meta, color = TextSecondary)
                                            }
                                            Text("▶", style = RvhType.Meta, color = MovieAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSeries?.let { series ->
        val cleanCandidate = editedSeriesTitle.trim().replace(Regex("\\s+"), " ")
        val currentUris = editingSeriesUris.ifEmpty { series.episodes.flatMap { it.identityCorrectionUris } }.toSet()
        val normalizedCandidate = cleanCandidate.lowercase().filter(Char::isLetterOrDigit)
        val collidingSeries = SeriesIntelligence.group(movies, seriesTitleOverrides).firstOrNull { other ->
            other.episodes.none { it.video.uri in currentUris } &&
                other.title.lowercase().filter(Char::isLetterOrDigit) == normalizedCandidate && normalizedCandidate.isNotBlank()
        }
        val renameBlocked = collidingSeries != null
        AlertDialog(
            onDismissRequest = { editingSeries = null },
            title = { Text("Correct series identity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This changes the library identity for ${currentUris.size} selected episode files. Original filenames and playback history stay unchanged.", style = RvhType.Meta, color = TextSecondary)
                    OutlinedTextField(
                        value = editedSeriesTitle,
                        onValueChange = { editedSeriesTitle = it },
                        singleLine = true,
                        label = { Text("Series name") },
                        isError = renameBlocked,
                    )
                    if (renameBlocked) {
                        Text(
                            "This name already belongs to another series (${collidingSeries?.title}). Saving is blocked to prevent an accidental merge. Choose a distinct name instead.",
                            style = RvhType.Meta,
                            color = Color(0xFFFFB36B),
                        )
                    } else {
                        Text("This correction applies only to the selected series group. It will not merge other shows or rename files.", style = RvhType.Meta, color = TextSecondary)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = cleanCandidate.isNotBlank() && !renameBlocked, onClick = {
                    val uris = currentUris.toList()
                    appSettings.renameSeries(uris, cleanCandidate, movies)
                    uris.forEach { seriesTitleOverrides[it] = cleanCandidate }
                    editingSeries = null
                }) { Text("SAVE CORRECTION") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val uris = editingSeriesUris.ifEmpty { series.episodes.flatMap { it.identityCorrectionUris } }
                        appSettings.clearSeriesNameOverride(uris)
                        uris.forEach(seriesTitleOverrides::remove)
                        editingSeries = null
                    }) { Text("RESET") }
                    TextButton(onClick = { editingSeries = null }) { Text("CANCEL") }
                }
            },
        )
    }

}

private fun towerNextForCommand(label: String, progress: Int): String = when {
    label == "RESUME NEXT" -> if (progress >= 75) "FINISH" else "RESUME"
    label == "PIT PLAN" -> "WATCH LATER"
    label == "QUALIFYING PICK" -> "QUALIFY"
    else -> "PLAY NEXT"
}

@Composable
private fun MediaFocusMode(
    movie: LocalVideoEntity,
    actionLabel: String,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onWatchLater: () -> Unit,
    onDetails: () -> Unit,
    onExit: () -> Unit,
) {
    val progress = if (movie.durationMs > 0L) {
        (movie.resumePositionMs.coerceIn(0L, movie.durationMs) * 100L / movie.durationMs).toInt()
    } else 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(20.dp), blurRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MEDIA FOCUS MODE", style = RvhType.Meta, color = TextSecondary)
                Text(movie.displayName.substringBeforeLast('.'), style = RvhType.ScreenTitle, color = Color.White, maxLines = 2)
            }
            TextButton(onClick = onExit) { Text("EXIT", style = RvhType.Meta, color = Color.White) }
        }
        Text(
            when { progress >= 75 -> "FINAL STRETCH  •  $progress% COMPLETE"
                progress > 0 -> "SESSION LOCKED  •  $progress% COMPLETE"
                movie.isWatchLater -> "QUEUED  •  READY TO LAUNCH"
                movie.isFavorite -> "QUALIFYING  •  READY TO LAUNCH"
                else -> "READY TO LAUNCH" },
            style = RvhType.Meta, color = TextSecondary
        )
        Box(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(50.dp)).padding(vertical = 3.dp)) {
            Box(modifier = Modifier.fillMaxWidth(progress / 100f).background(Color.White, RoundedCornerShape(50.dp)).padding(vertical = 3.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CommandBarButton("▶ $actionLabel", Modifier.weight(1.4f), onPlay)
            CommandBarButton(if (movie.isFavorite) "★ FAV" else "☆ FAV", Modifier.weight(.8f), onFavorite)
            CommandBarButton(if (movie.isWatchLater) "✓ LATER" else "＋ LATER", Modifier.weight(.9f), onWatchLater)
            CommandBarButton("INFO", Modifier.weight(.6f), onDetails)
        }
        Text("FOCUS LOCK  •  ONE TARGET  •  ONE COMMAND  •  ZERO DISTRACTIONS", style = RvhType.Meta, color = TextSecondary)
    }
}

@Composable
private fun CommandBarButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.background(Color.White.copy(alpha = 0.075f), RoundedCornerShape(9.dp)),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(label, style = RvhType.Meta, color = Color.White, maxLines = 1)
    }
}

/** Uses a locally extracted episode frame as series artwork; no network lookup or fake poster metadata. */
@Composable
private fun SeriesLocalArtwork(
    video: LocalVideoEntity,
    artworkWidth: androidx.compose.ui.unit.Dp = 68.dp,
    artworkHeight: androidx.compose.ui.unit.Dp = 96.dp,
    landscape: Boolean = false,
    allowGeneration: Boolean = true,
) {
    val context = LocalContext.current
    val thumbnailModel = rememberRvhThumbnailModel(
        video.uri,
        video.dateModifiedEpochSeconds,
        240,
        360,
        enabled = allowGeneration,
    )
    val request = remember(video.uri, video.dateModifiedEpochSeconds, thumbnailModel) {
        ImageRequest.Builder(context)
            .data(thumbnailModel)
            .size(240, 360)
            .memoryCacheKey("rvh-series-art:${video.uri}:${video.dateModifiedEpochSeconds}")
            .diskCacheKey("rvh-series-art:${video.uri}:${video.dateModifiedEpochSeconds}")
            .crossfade(false)
            .build()
    }
    val artworkModifier = if (landscape) {
        Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    } else {
        Modifier.width(artworkWidth).height(artworkHeight)
    }
    Box(
        artworkModifier
            .clip(RoundedCornerShape(14.dp))
            .background(com.rvh.video.ui.theme.Surface1),
    ) {
        AsyncImage(
            model = request,
            contentDescription = "Local artwork from ${video.displayName}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (thumbnailModel == null) {
            RvhArtworkLoading(Modifier.fillMaxSize())
        }
    }
}
