package com.example.superlighting.domain.model

data class LiveWallpaperSource(
    val source: String = "",
    val remoteType: Int = REMOTE_TYPE_IMAGE,
    val target: String = TARGET_BOTH
) {
    companion object {
        const val REMOTE_TYPE_IMAGE = 1
        const val REMOTE_TYPE_GIF = 2
        const val REMOTE_TYPE_VIDEO = 3

        const val TARGET_HOME = "home"
        const val TARGET_LOCK = "lock"
        const val TARGET_BOTH = "both"
    }
}
