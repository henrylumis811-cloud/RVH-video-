package com.rvh.video.ui.movies

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory
import com.rvh.video.ui.components.RvhArtworkLoading
import com.rvh.video.ui.components.RecategorizeMenu
import com.rvh.video.ui.components.formatDuration
import com.rvh.video.ui.components.rememberRvhThumbnailModel
import com.rvh.video.ui.theme.MovieAccent
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.Surface1
import com.rvh.video.ui.theme.TextSecondary


/** Shared geometry for Movies and Series overview cards. */
internal object MovieLibraryCardStyle {
    val ArtworkCornerRadius = 14.dp
    val ContentSpacing = 6.dp
}

/**
 * Movie grid card deliberately follows MusicVideoGridCard's compact landscape pattern:
 * artwork first, title underneath, then quiet metadata. The media grid remains responsible
 * for spacing and scrolling; this card never adds a second framed information panel.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MovieGridCard(
    movie: LocalVideoEntity,
    onClick: () -> Unit,
    onRecategorize: (VideoCategory) -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCollection: () -> Unit = {},
    isWatchLater: Boolean = movie.isWatchLater,
    onToggleWatchLater: () -> Unit = {},
    onDetails: () -> Unit = {},
    modifier: Modifier = Modifier,
    performanceMode: Boolean = false,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val thumbnailModel = rememberRvhThumbnailModel(
        movie.uri, movie.dateModifiedEpochSeconds, 360, 210,
        enabled = !performanceMode,
    )
    val request = remember(movie.uri, movie.dateModifiedEpochSeconds, thumbnailModel) {
        ImageRequest.Builder(context)
            .data(thumbnailModel)
            .size(360, 210)
            .memoryCacheKey("rvh-movie-grid:${movie.uri}:${movie.dateModifiedEpochSeconds}:canonical")
            .diskCacheKey("rvh-movie-grid:${movie.uri}:${movie.dateModifiedEpochSeconds}:canonical")
            .crossfade(false)
            .build()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MovieLibraryCardStyle.ContentSpacing),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(MovieLibraryCardStyle.ArtworkCornerRadius))
                .background(Surface1)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                ),
        ) {
            AsyncImage(
                model = request,
                contentDescription = movie.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
            if (thumbnailModel == null) {
                RvhArtworkLoading(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            }

            // Keep resume progress subtle and attached to the artwork, as in a streaming library.
            if (movie.durationMs > 0L && movie.resumePositionMs > 0L) {
                val progress = (movie.resumePositionMs.toFloat() / movie.durationMs.toFloat())
                    .coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.30f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MovieAccent),
                    )
                }
            }

            RecategorizeMenu(
                expanded = menuExpanded,
                currentCategory = movie.effectiveCategory,
                onDismiss = { menuExpanded = false },
                onAddToCollection = { menuExpanded = false; onAddToCollection() },
                isFavorite = movie.isFavorite,
                onToggleFavorite = onToggleFavorite,
                isWatchLater = isWatchLater,
                onToggleWatchLater = onToggleWatchLater,
                onDetails = onDetails,
                onSelect = {
                    onRecategorize(it)
                    menuExpanded = false
                },
            )
        }

        Text(
            text = movie.displayName.substringBeforeLast('.'),
            style = RvhType.CardTitle,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${formatDuration(movie.durationMs)}  •  ${movie.folderName.ifBlank { "Movies" }}",
            style = RvhType.Meta,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

