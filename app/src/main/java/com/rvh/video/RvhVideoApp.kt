package com.rvh.video

import android.app.Application
import android.app.ActivityManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.rvh.video.player.PlaybackClient
import com.rvh.video.player.PlaybackSessionStore

/** Application-wide UI dependencies. The playback engine itself is service-owned. */
class RvhVideoApp : Application(), ImageLoaderFactory {

    /** UI-side playback boundary; the actual player is owned by PlaybackService. */
    val playbackClient: PlaybackClient by lazy { PlaybackClient(PlaybackSessionStore(this)) }

    override fun newImageLoader(): ImageLoader {
        // Keep decoded image retention conservative on entry-level devices.
        // The percentage scales with the device, while the ceiling prevents
        // high-memory phones from reserving an unnecessarily large UI cache.
        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val memoryClassBytes = activityManager.memoryClass.toLong() * 1024L * 1024L
        // Coil 2.x accepts an Int byte count here. The bounds above keep the
        // conversion safely below Int.MAX_VALUE (8–32 MiB).
        val memoryCacheBytes = (memoryClassBytes * 0.12)
            .toLong()
            .coerceIn(8L * 1024L * 1024L, 32L * 1024L * 1024L)
            .toInt()

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(memoryCacheBytes)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("thumbnail_cache"))
                    .maxSizePercent(0.06)
                    .build()
            }
            .build()
    }
}
