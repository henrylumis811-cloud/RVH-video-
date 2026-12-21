package com.rvh.video.ui.components

import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.data.model.VideoCategory

/** A human-readable fallback for provider-generated opaque filenames. */
fun LocalVideoEntity.mediaDisplayTitle(): String {
    val raw = displayName.substringBeforeLast('.', displayName).trim()
    val hexLike = raw.count { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
    val opaque = raw.length >= 24 && hexLike >= raw.length * 0.82
    if (raw.isNotBlank() && !opaque) {
        return raw.replace('_', ' ').replace(Regex("\\s+"), " ").trim()
    }
    val folder = folderName.trim()
    return when {
        folder.isNotBlank() && effectiveCategory == VideoCategory.SHORT -> "Short from $folder"
        effectiveCategory == VideoCategory.SHORT -> "Untitled Short"
        folder.isNotBlank() -> "Video from $folder"
        else -> "Untitled video"
    }
}
