package com.example.data.model

data class TranscriptSegment(
    val episodeId: Long,
    val startSeconds: Int,
    val endSeconds: Int,
    val text: String
)
