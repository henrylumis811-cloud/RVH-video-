import com.rvh.video.data.model.LocalVideoEntity
import com.rvh.video.ui.movies.SeriesIntelligence
fun video(uri:String,name:String,folder:String,path:String,modified:Long)=LocalVideoEntity(uri,name,1000,1920,1080,modified,0,path,folder)
fun main() {
 val a=video("a","Other Show S01E01 - Pilot.mkv","Folder Show","TV/Folder Show/Season 1/",1)
 val b=video("b","Other Show S01E02 - Second.mkv","Folder Show","TV/Folder Show/Season 1/",2)
 val c=video("c","Other Show S01E03 - Third.mkv","Different Folder","TV/Different Folder/Season 1/",3)
 val groups=SeriesIntelligence.group(listOf(a,b,c))
 val evidence=groups.single().identityEvidence
 check(evidence.size==2)
 check(evidence.first().alternativeTitle=="Folder Show")
 check(evidence.first().affectedFileCount==2)
 check(evidence.first().exampleFiles.size==2)
 check(groups.single().episodes.size==3)
 println("identity evidence aggregation runtime checks passed")
}
