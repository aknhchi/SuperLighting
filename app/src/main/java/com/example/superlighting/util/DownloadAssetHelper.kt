package com.example.superlighting.util

import android.content.Context
import coil3.imageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadAssetHelper @Inject constructor() {

    /**
     * Preloads an asset (Image or Video) to local cache or filesDir.
     * @return Local File path for Videos, or the original URL for Images (which is now in Coil cache), or null if failed.
     */
    suspend fun preloadAsset(context: Context, url: String, isVideo: Boolean): String? {
        return withContext(Dispatchers.IO) {
            try {
                if (url.isEmpty() || !url.startsWith("http")) return@withContext url

                if (isVideo) {
                    val ext = if (url.endsWith(".gif", true)) "gif" else "mp4"
                    val fileName = "cached_video_${url.hashCode()}.$ext"
                    val file = File(context.filesDir, fileName)
                    
                    if (file.exists()) return@withContext file.toURI().toString()

                    URL(url).openStream().use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    return@withContext file.toURI().toString()
                } else {
                    // Preload Image via Coil 3
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        // By executing it, Coil downloads and stores it into DiskCache
                        .build()
                        
                    val result = context.imageLoader.execute(request)
                    if (result is coil3.request.SuccessResult) {
                         Timber.d("Coil Preload Success: $url")
                         return@withContext url
                    } else if (result is coil3.request.ErrorResult) {
                         Timber.e(result.throwable, "Coil Preload Failed: $url")
                         return@withContext url // Still return url, maybe preview will retry
                    }
                    return@withContext url
                }
            } catch (e: Exception) {
                Timber.e(e, "Preload Exception for $url")
                // Return original url as fallback so the preview screen can try fetching again
                return@withContext url
            }
        }
    }
}
