package com.cloudisle.music.playback

enum class CacheTaskState { QUEUED, DOWNLOADING, DONE, FAILED }

data class CacheTaskStatus(
    val songId: Long,
    val title: String,
    val artist: String,
    val cachedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSecond: Long = 0L,
    val state: CacheTaskState = CacheTaskState.QUEUED,
) {
    val progress: Float
        get() = when {
            state == CacheTaskState.DONE -> 1f
            totalBytes > 0L -> (cachedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}
