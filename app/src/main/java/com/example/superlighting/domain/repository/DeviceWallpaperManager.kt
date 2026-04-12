package com.example.superlighting.domain.repository

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH
}

@Singleton
class DeviceWallpaperManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val wallpaperManager: WallpaperManager = WallpaperManager.getInstance(context)

    suspend fun setWallpaper(source: String, target: WallpaperTarget): Boolean {
        return withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = loadBitmap(source) ?: return@runCatching false
                val cropped = bitmap.centerCrop(
                    context.resources.displayMetrics.widthPixels,
                    context.resources.displayMetrics.heightPixels
                )

                when (target) {
                    WallpaperTarget.HOME -> {
                        wallpaperManager.setBitmap(
                            cropped,
                            null,
                            true,
                            WallpaperManager.FLAG_SYSTEM
                        )
                    }
                    WallpaperTarget.LOCK -> {
                        wallpaperManager.setBitmap(
                            cropped,
                            null,
                            true,
                            WallpaperManager.FLAG_LOCK
                        )
                    }
                    WallpaperTarget.BOTH -> {
                        wallpaperManager.setBitmap(
                            cropped,
                            null,
                            true,
                            WallpaperManager.FLAG_SYSTEM
                        )
                        wallpaperManager.setBitmap(
                            cropped,
                            null,
                            true,
                            WallpaperManager.FLAG_LOCK
                        )
                    }
                }

                true
            }.getOrElse { throwable ->
                Timber.e(throwable, "Failed to set wallpaper: %s", source)
                false
            }
        }
    }

    private fun loadBitmap(source: String): Bitmap? {
        if (source.isBlank()) return null

        val uri = Uri.parse(source)
        val stream: InputStream? = when {
            source.startsWith("http://", ignoreCase = true) ||
                source.startsWith("https://", ignoreCase = true) -> {
                URL(source).openStream()
            }
            uri.scheme.equals("content", ignoreCase = true) ||
                uri.scheme.equals("file", ignoreCase = true) -> {
                context.contentResolver.openInputStream(uri)
            }
            else -> {
                runCatching {
                    context.contentResolver.openInputStream(Uri.fromFile(java.io.File(source)))
                }.getOrNull()
            }
        }

        return stream.use { input ->
            input?.let(BitmapFactory::decodeStream)
        }
    }

    private fun Bitmap.centerCrop(targetWidth: Int, targetHeight: Int): Bitmap {
        if (targetWidth <= 0 || targetHeight <= 0) return this
        if (width == targetWidth && height == targetHeight) return this

        val sourceRect = Rect(0, 0, width, height)
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val scale = maxOf(
            targetWidth.toFloat() / width.toFloat(),
            targetHeight.toFloat() / height.toFloat()
        )
        val scaledWidth = width * scale
        val scaledHeight = height * scale
        val left = ((targetWidth - scaledWidth) / 2f).toInt()
        val top = ((targetHeight - scaledHeight) / 2f).toInt()
        val scaledRect = Rect(left, top, (left + scaledWidth).toInt(), (top + scaledHeight).toInt())

        canvas.drawBitmap(this, sourceRect, scaledRect, null)
        return output
    }
}
