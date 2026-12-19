package com.rvh.video.data.classification

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory

/** Resolves an ACTION_VIEW video without inserting or mutating a library row. */
object ExternalVideoResolver {
    data class Resolution(
        val video: LocalVideoEntity,
        val category: VideoCategory,
        val fromLibrary: Boolean,
    )

    suspend fun resolve(
        context: Context,
        uriString: String,
        libraryLookup: suspend (String) -> LocalVideoEntity?,
    ): Resolution {
        val existing = runCatching { libraryLookup(uriString) }.getOrNull()
        if (existing != null) {
            return Resolution(
                existing,
                ExternalVideoCategoryPolicy.fromLibrary(existing.userOverrideCategory, existing.heuristicCategory),
                fromLibrary = true,
            )
        }

        val uri = Uri.parse(uriString)
        val name = queryDisplayName(context.contentResolver, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "External video"
        val folder = queryRelativePath(context.contentResolver, uri).orEmpty()
        val metadata = readMetadata(context, uri)
        val width = metadata?.width ?: 0
        val height = metadata?.height ?: 0
        val duration = metadata?.durationMs ?: 0L
        val rotation = metadata?.rotation ?: 0
        val (displayWidth, displayHeight) = if (rotation == 90 || rotation == 270) {
            height to width
        } else {
            width to height
        }
        val category = ExternalVideoCategoryPolicy.fromMetadata(
            RawVideoMetrics(displayWidth, displayHeight, duration, folder)
        )
        val now = System.currentTimeMillis() / 1000L
        val transientVideo = LocalVideoEntity(
            uri = uriString,
            displayName = name,
            durationMs = duration,
            widthPx = displayWidth,
            heightPx = displayHeight,
            folderName = folder,
            relativePath = folder,
            dateModifiedEpochSeconds = now,
            heuristicCategory = category,
            userOverrideCategory = null,
            classifiedAtEpochSeconds = now,
        )
        return Resolution(transientVideo, category, fromLibrary = false)
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun queryRelativePath(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(MediaStore.Video.Media.RELATIVE_PATH), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private data class Metadata(val width: Int, val height: Int, val durationMs: Long, val rotation: Int)

    private fun readMetadata(context: Context, uri: Uri): Metadata? = try {
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource(context, uri)
            Metadata(
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0,
            )
        }
    } catch (_: Exception) {
        null
    }
}
