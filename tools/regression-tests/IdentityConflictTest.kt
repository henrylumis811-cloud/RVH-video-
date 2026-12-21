import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.ui.movies.SeriesIntelligence
fun main() {
 val v = LocalVideoEntity("u", "Other Show S01E01 - Pilot.mkv", 1000, 1920, 1080, "Folder Show", "TV/Folder Show/Season 1/", 1, resumePositionMs=0)
 val parsed = SeriesIntelligence.parseEpisode(v)!!
 check(parsed.first == "Other Show")
 check(parsed.second.conflictingSeriesTitles == listOf("Folder Show"))
 val same = v.copy(displayName="FOLDER SHOW S01E01 - Pilot.mkv")
 check(SeriesIntelligence.parseEpisode(same)!!.second.conflictingSeriesTitles.isEmpty())
 val next = v.copy(uri = "u2", displayName = "Other Show S01E02 - Second.mkv")
 check(SeriesIntelligence.group(listOf(v)).isEmpty()) // One episode alone is not a series.
 val groups = SeriesIntelligence.group(listOf(v, next))
 check(groups.single().episodes.first { it.episode == 1 }.conflictingSeriesTitles == listOf("Folder Show"))
 println("series identity conflict runtime checks passed")
}
