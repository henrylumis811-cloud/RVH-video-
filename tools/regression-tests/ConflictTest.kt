import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.ui.movies.*
fun ep(uri:String,name:String,start:Int,end:Int=start,part:Int?=null)=SeriesEpisode(LocalVideoEntity(uri,name,1000,1920,1080,1),1,start,"Episode $start",part,end.takeIf{it!=start})
fun main(){
 val season=SeriesSeason(1,listOf(ep("a","Show.S01E01.mkv",1),ep("b","Show.S01E01-E02.mkv",1,2),ep("c","Show.S01E03-Part1.mkv",3,3,1),ep("d","Show.S01E03-Part2.mkv",3,3,2)))
 check(season.numberingConflicts.size==1)
 check(season.numberingConflicts.single().episodeNumber==1)
 check(season.numberingConflicts.single().claims.size==2)
 check(season.overlappingEpisodeNumbers==listOf(1))
 println("4 numbering conflict assertions passed")
}
