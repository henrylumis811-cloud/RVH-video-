package com.rvh.video.ui.home
import com.rvh.video.ui.theme.Surface0

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory
import com.rvh.video.R
import com.rvh.video.ui.components.rememberRvhThumbnailModel
import com.rvh.video.ui.components.formatDuration
import com.rvh.video.ui.components.mediaDisplayTitle
import com.rvh.video.ui.theme.AccentTeal
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.Surface1
import com.rvh.video.ui.theme.Surface2
import com.rvh.video.ui.theme.TextSecondary
import com.rvh.video.ui.theme.TextTertiary
import com.rvh.video.ui.theme.glassSurface

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMedia: (LocalVideoEntity, List<LocalVideoEntity>) -> Unit,
    onOpenMovies: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenShorts: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onToggleFavorite: (LocalVideoEntity) -> Unit,
) {
    val recent by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val count by viewModel.libraryCount.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val folderGroups by viewModel.folderGroups.collectAsStateWithLifecycle()

    val savedHomeScroll = remember { viewModel.homeScrollPosition() }
    val homeListState = rememberLazyListState(
        initialFirstVisibleItemIndex = savedHomeScroll.first,
        initialFirstVisibleItemScrollOffset = savedHomeScroll.second,
    )
    val isScrolling = homeListState.isScrollInProgress

    LaunchedEffect(homeListState, viewModel) {
        snapshotFlow { homeListState.firstVisibleItemIndex to homeListState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) -> viewModel.saveHomeScrollPosition(index, offset) }
    }

    // Home is a curated dashboard, not a stack of overlapping recommendation rails.
    val favoriteUris = remember(favorites) { favorites.mapTo(hashSetOf()) { it.uri } }
    val curatedContinueWatching = remember(continueWatching, favoriteUris) {
        continueWatching.filterNot { it.uri in favoriteUris }.take(8)
    }
    val curatedRecent = remember(recent, favoriteUris, curatedContinueWatching) {
        val used = favoriteUris + curatedContinueWatching.map { it.uri }
        recent.filter { it.uri !in used }.take(12)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.42f to Color.Black.copy(alpha = 0.28f),
                        0.72f to Color.Black.copy(alpha = 0.52f),
                        1f to Surface0.copy(alpha = 0.96f)
                    )
                )
        )

        LazyColumn(
            state = homeListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
        item {
            val heroScale = if (isScrolling) {
                1f
            } else {
                val transition = rememberInfiniteTransition(label = "hero_motion")
                val animatedScale by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.035f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(9000),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "hero_scale"
                )
                animatedScale
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .scale(heroScale)
                    .clip(RoundedCornerShape(30.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.rvh_hero_car),
                    contentDescription = "RVH cinematic automotive background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.18f),
                            0.42f to Color.Black.copy(alpha = 0.08f),
                            0.68f to Color.Black.copy(alpha = 0.28f),
                            1f to Color.Black.copy(alpha = 0.92f)
                        )
                    )
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 0.52f),
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.08f)
                        )
                    )
                )
                Column(
                    Modifier.align(Alignment.BottomStart).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("RVH • AUTOMOTIVE EDITION", style = RvhType.Meta, color = AccentTeal)
                    Text("Drive. Watch.\nRepeat.", style = RvhType.ScreenTitle, color = Color.White)
                    Text(
                        "$count items in your private library",
                        style = RvhType.Meta,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(AccentTeal)
                                .clickable(onClick = onOpenMovies)
                                .padding(horizontal = 18.dp, vertical = 11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                Text("Open Movies", style = RvhType.CardTitle, color = Color.Black)
                            }
                        }
                        androidx.compose.material3.IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(44.dp)
                                .glassSurface(shape = RoundedCornerShape(50.dp))
                        ) {
                            Icon(Icons.Filled.Search, "Search library", tint = Color.White)
                        }
                        androidx.compose.material3.IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(44.dp)
                                .glassSurface(shape = RoundedCornerShape(50.dp))
                        ) {
                            Icon(Icons.Filled.Settings, "Settings", tint = Color.White)
                        }
                    }
                }
            }
        }

        // One compact destination row replaces the former cockpit and duplicate
        // universal-action panels. The hero already owns Search and Settings.
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { CommandCard("Shorts", "Quick clips", Icons.Filled.PlayCircle, onOpenShorts) }
                item { CommandCard("Music", "Music videos", Icons.Filled.MusicNote, onOpenMusic) }
                item { CommandCard("Collections", "Your shelves", Icons.Filled.FolderCopy, onOpenCollections) }
            }
        }

        if (curatedContinueWatching.isNotEmpty()) {
            item { SectionHeader("Continue watching", "Pick up where you left off") }
            item {
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(curatedContinueWatching, key = { it.uri }, contentType = { "home-continue" }) { video ->
                        ContinueCard(video) { onOpenMedia(video, curatedContinueWatching) }
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) {
            item { SectionHeader("Your favorites", "Saved for another watch") }
            item {
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(favorites, key = { it.uri }, contentType = { "home-favorite" }) { video ->
                        RecentCard(video, { onOpenMedia(video, favorites) }, onFavorite = { onToggleFavorite(video) })
                    }
                }
            }
        }

        if (curatedRecent.isNotEmpty()) {
            item { SectionHeader("Recently added") }
            item {
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(curatedRecent, key = { it.uri }, contentType = { "home-recent" }) { video -> RecentCard(video, onClick = { onOpenMedia(video, curatedRecent) }) }
                }
            }
        }
        if (folderGroups.isNotEmpty()) {
            item { SectionHeader("Explore your folders", "Grouped from your local library") }
            item {
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(folderGroups, key = { it.first }, contentType = { "home-folder" }) { (folder, size) ->
                        Column(
                            Modifier
                                .width(190.dp)
                                .glassSurface(shape = RoundedCornerShape(18.dp))
                                .clickable { onOpenFolder(folder) }
                                .padding(16.dp)
                        ) {
                            Icon(Icons.Filled.FolderCopy, null, tint = AccentTeal, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(folder, style = RvhType.CardTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("$size ${if (size == 1) "item" else "items"}", style = RvhType.Meta, color = TextSecondary)
                        }
                    }
                }
            }
        }

        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = RvhType.CardTitle, color = Color.White)
            if (subtitle != null) Text(subtitle, style = RvhType.Meta, color = TextTertiary)
        }
    }
}


@Composable
private fun CommandCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(150.dp).height(104.dp).glassSurface(shape = RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, null, tint = AccentTeal, modifier = Modifier.size(24.dp))
        Column {
            Text(title, style = RvhType.CardTitle, color = Color.White)
            Text(subtitle, style = RvhType.Meta, color = TextSecondary)
        }
    }
}

@Composable
private fun ContinueCard(video: LocalVideoEntity, onClick: () -> Unit) {
    Column(Modifier.width(if (video.effectiveCategory == VideoCategory.SHORT) 164.dp else 220.dp).clickable(onClick = onClick)) {
        MediaThumb(video, Modifier.fillMaxWidth().aspectRatio(if (video.effectiveCategory == VideoCategory.SHORT) 3f / 4f else 16f / 9f))
        Spacer(Modifier.height(8.dp))
        Text(video.mediaDisplayTitle(), style = RvhType.CardTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        val progress = if (video.durationMs > 0) (video.resumePositionMs.toFloat() / video.durationMs).coerceIn(0f, 1f) else 0f
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Surface2)) {
            Box(Modifier.fillMaxWidth(progress).height(3.dp).background(AccentTeal))
        }
        Spacer(Modifier.height(4.dp))
        Text("Continue from ${formatDuration(video.resumePositionMs)} of ${formatDuration(video.durationMs)}", style = RvhType.Meta, color = TextSecondary)
    }
}

@Composable
private fun RecentCard(video: LocalVideoEntity, onClick: () -> Unit, onFavorite: (() -> Unit)? = null) {
    Column(Modifier.width(if (video.effectiveCategory == VideoCategory.SHORT) 154.dp else 190.dp).clickable(onClick = onClick)) {
        Box {
            MediaThumb(video, Modifier.fillMaxWidth().aspectRatio(if (video.effectiveCategory == VideoCategory.SHORT) 3f / 4f else 16f / 9f))
            if (onFavorite != null) {
                androidx.compose.material3.IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Filled.Favorite, null, tint = AccentTeal, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(video.mediaDisplayTitle(), style = RvhType.CardTitle, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("${categoryLabel(video.effectiveCategory)}  •  ${formatDuration(video.durationMs)}", style = RvhType.Meta, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun MediaThumb(video: LocalVideoEntity, modifier: Modifier) {
    val context = LocalContext.current
    val isShort = video.effectiveCategory == VideoCategory.SHORT
    val targetWidth = if (isShort) 360 else 640
    val targetHeight = if (isShort) 480 else 360
    val thumbnailModel = rememberRvhThumbnailModel(video.uri, video.dateModifiedEpochSeconds, targetWidth, targetHeight)
    val imageRequest = remember(video.uri, video.dateModifiedEpochSeconds, thumbnailModel, targetWidth, targetHeight) {
        ImageRequest.Builder(context)
            .data(thumbnailModel)
            .size(targetWidth, targetHeight)
            .memoryCacheKey("rvh-home:${video.uri}:${video.dateModifiedEpochSeconds}:canonical")
            .diskCacheKey("rvh-home:${video.uri}:${video.dateModifiedEpochSeconds}:canonical")
            .crossfade(false)
            .build()
    }
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Surface1)) {
        AsyncImage(
            model = imageRequest,
            contentDescription = video.mediaDisplayTitle(),
            contentScale = if (isShort) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (video.resumePositionMs > 0) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(34.dp).glassSurface(shape = RoundedCornerShape(50), blurRadius = 8.dp).padding(7.dp))
        }
    }
}

private fun categoryLabel(category: VideoCategory): String = when (category) {
    VideoCategory.MOVIE -> "Movie"
    VideoCategory.MUSIC_VIDEO -> "Music"
    VideoCategory.SHORT -> "Short"
}
