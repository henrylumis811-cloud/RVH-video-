package com.rvh.video.data.model

/** Lightweight fixtures for the standalone pure-Kotlin series regression harnesses. */
data class LocalVideoEntity(
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val widthPx: Int,
    val heightPx: Int,
    val dateModifiedEpochSeconds: Long,
    val resumePositionMs: Long = 0L,
    val relativePath: String = "",
    val folderName: String = "",
) {
    constructor(
        uri: String,
        displayName: String,
        durationMs: Long,
        widthPx: Int,
        heightPx: Int,
        folderName: String,
        relativePath: String,
        dateModifiedEpochSeconds: Long,
        resumePositionMs: Long = 0L,
    ) : this(
        uri, displayName, durationMs, widthPx, heightPx,
        dateModifiedEpochSeconds, resumePositionMs, relativePath, folderName,
    )

    constructor(
        uri: String,
        displayName: String,
        folderName: String,
        relativePath: String,
        widthPx: Int,
        heightPx: Int,
        durationMs: Long,
        dateModifiedEpochSeconds: Long,
    ) : this(
        uri, displayName, durationMs, widthPx, heightPx,
        dateModifiedEpochSeconds, 0L, relativePath, folderName,
    )
}

data class PlaybackHistoryEntity(
    val videoUri: String,
    val lastPositionMs: Long = 0L,
    val lastPlayedEpochMs: Long = 0L,
    val playCount: Int = 0,
    val completed: Boolean = false,
)
