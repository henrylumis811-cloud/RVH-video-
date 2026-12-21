import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.ui.movies.SeriesIntelligence

fun main() {
 val low = LocalVideoEntity("file://a", "Show S01E02 - The Arrival.mkv", "Show", "TV/Show/", 1280,720,1800000, dateModifiedEpochSeconds=10)
 val high = LocalVideoEntity("file://b", "Show S01E02 - Arrival.mkv", "Show", "TV/Show/", 1920,1080,1800000, dateModifiedEpochSeconds=20)
 val next = high.copy(uri = "file://next", displayName = "Show S01E03 - Third.mkv")
 val group = SeriesIntelligence.group(listOf(low, high, next)).single()
 val episode = group.episodes.first { it.episode == 2 }
 check(episode.video.uri == "file://b")
 check(episode.equivalentCopyCount == 2)
 check(episode.conflictingTitles == listOf("Arrival", "The Arrival"))
 val stable = SeriesIntelligence.group(listOf(high, low, next)).single().episodes.first { it.episode == 2 }
 check(stable.video.uri == episode.video.uri && stable.conflictingTitles == episode.conflictingTitles)
 val same = SeriesIntelligence.group(listOf(
  low.copy(uri="file://c", displayName="Show S01E02 - THE ARRIVAL.mkv"),
  low.copy(uri="file://d", displayName="Show S01E02 - The Arrival.mkv"),
  next,
 )).single().episodes.first { it.episode == 2 }
 check(same.conflictingTitles.isEmpty())
 println("title conflict runtime checks passed")
}
