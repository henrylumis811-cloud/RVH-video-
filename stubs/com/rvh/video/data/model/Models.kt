package com.rvh.video.data.model
 data class LocalVideoEntity(val uri:String,val displayName:String,val durationMs:Long,val widthPx:Int,val heightPx:Int,val dateModifiedEpochSeconds:Long,val resumePositionMs:Long=0L,val relativePath:String="",val folderName:String="")
 data class PlaybackHistoryEntity(val videoUri:String,val lastPositionMs:Long=0L,val lastPlayedEpochMs:Long=0L,val playCount:Int=1,val completed:Boolean=false)
