import com.rvh.video.data.classification.ExternalVideoCategoryPolicy
import com.rvh.video.data.classification.RawVideoMetrics
import com.rvh.video.data.model.VideoCategory

/** Standalone regression harness; run with kotlinc alongside the three pure production files. */
fun main() {
    check(
        ExternalVideoCategoryPolicy.fromLibrary(VideoCategory.SHORT, VideoCategory.MOVIE) == VideoCategory.SHORT,
    ) { "A manual Short override must beat a Movie heuristic." }
    check(
        ExternalVideoCategoryPolicy.fromLibrary(VideoCategory.MUSIC_VIDEO, VideoCategory.SHORT) == VideoCategory.MUSIC_VIDEO,
    ) { "A manual Music Video override must beat a Short heuristic." }
    check(
        ExternalVideoCategoryPolicy.fromLibrary(null, VideoCategory.MOVIE) == VideoCategory.MOVIE,
    ) { "Without an override, the stored library classification must be used." }
    check(
        ExternalVideoCategoryPolicy.fromMetadata(RawVideoMetrics(720, 1280, 30_000, "")) == VideoCategory.SHORT,
    ) { "Unindexed vertical videos must route to Shorts." }
    check(
        ExternalVideoCategoryPolicy.fromMetadata(RawVideoMetrics(1920, 1080, 180_000, "Music Videos/")) == VideoCategory.MUSIC_VIDEO,
    ) { "Music-folder metadata must classify as Music Video when duration fits." }
    check(
        ExternalVideoCategoryPolicy.fromMetadata(RawVideoMetrics(1920, 1080, 5_400_000, "Downloads/")) == VideoCategory.MOVIE,
    ) { "Long horizontal videos must route to Movies." }
    check(
        ExternalVideoCategoryPolicy.fromMetadata(RawVideoMetrics(0, 0, 0, "")) == VideoCategory.MOVIE,
    ) { "Unreadable metadata must use the classifier's conservative Movie fallback." }
    println("External Open With routing checks passed.")
}
