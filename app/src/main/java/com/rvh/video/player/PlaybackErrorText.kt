package com.rvh.video.player

import androidx.media3.common.PlaybackException

/**
 * Converts Media3's technical decoder/source errors into concise user-facing
 * messages. Raw exception messages are intentionally kept out of the UI because
 * they vary by device/codec and often expose implementation details.
 */
fun friendlyPlaybackError(error: PlaybackException?): String? {
    if (error == null) return null
    val code = error.errorCodeName.uppercase()
    return when {
        "FILE_NOT_FOUND" in code || "NO_PERMISSION" in code || "CONTENT_NOT_FOUND" in code ->
            "This file is no longer available or RVH Video cannot access it. Check the file or its permission."
        "DRM" in code ->
            "This media uses protection that RVH Video cannot currently play."
        "PARSING" in code || "MALFORMED" in code ->
            "This media file could not be read. It may be damaged or use an unsupported container."
        "DECODER" in code || "DECODING" in code || "CODEC" in code || "UNSUPPORTED" in code ->
            "This device cannot decode this media format. Try another audio or video format."
        "NETWORK" in code || "TIMEOUT" in code || "IO_" in code ->
            "The media could not be loaded. Check the connection or file access, then try again."
        else ->
            "Playback could not start. Try again, or choose another media file if the problem continues."
    }
}
