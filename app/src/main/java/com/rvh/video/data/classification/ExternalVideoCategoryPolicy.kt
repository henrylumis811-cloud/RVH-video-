package com.rvh.video.data.classification

import com.rvh.video.data.model.VideoCategory

/** Shared precedence rules for external opens: a stored manual choice always wins. */
object ExternalVideoCategoryPolicy {
    fun fromLibrary(userOverride: VideoCategory?, heuristicCategory: VideoCategory): VideoCategory =
        userOverride ?: heuristicCategory

    fun fromMetadata(metrics: RawVideoMetrics): VideoCategory = VideoClassifier.classify(metrics)
}
