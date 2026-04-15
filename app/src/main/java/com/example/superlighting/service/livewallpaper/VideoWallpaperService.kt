package com.example.superlighting.service.livewallpaper

import android.media.MediaPlayer
import android.net.Uri
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.superlighting.data.preferences.VideoWallpaperDataStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class VideoWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return VideoEngine()
    }

    inner class VideoEngine : Engine() {
        private var mediaPlayer: MediaPlayer? = null
        private val engineJob = Job()
        private val serviceScope = CoroutineScope(Dispatchers.Main + engineJob)
        private val dataStore by lazy { VideoWallpaperDataStore(applicationContext) }
        private var observeVideoJob: Job? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            observeVideoJob?.cancel()
            observeVideoJob = serviceScope.launch {
                dataStore.videoPathFlow.collectLatest { path ->
                    if (path.isNullOrBlank()) return@collectLatest
                    val file = File(path)
                    if (!file.exists()) return@collectLatest

                    withContext(Dispatchers.Main.immediate) {
                        playVideo(file, holder)
                    }
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            if (visible) {
                mediaPlayer?.start()
            } else {
                mediaPlayer?.pause()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            observeVideoJob?.cancel()
            observeVideoJob = null
            releasePlayer()
        }

        override fun onDestroy() {
            observeVideoJob?.cancel()
            observeVideoJob = null
            engineJob.cancel()
            releasePlayer()
            super.onDestroy()
        }

        private fun playVideo(file: File, holder: SurfaceHolder) {
            releasePlayer()
            mediaPlayer = MediaPlayer().apply {
                setSurface(holder.surface)
                setDataSource(applicationContext, Uri.fromFile(file))
                isLooping = true
                setVolume(0f, 0f)
                setOnPreparedListener { preparedPlayer ->
                    preparedPlayer.start()
                }
                setOnErrorListener { _, what, extra ->
                    Timber.w("Video wallpaper player error: what=%s, extra=%s", what, extra)
                    true
                }
                prepareAsync()
            }
        }

        private fun releasePlayer() {
            mediaPlayer?.let { player ->
                runCatching {
                    if (player.isPlaying) {
                        player.stop()
                    }
                }
                runCatching {
                    player.release()
                }
            }
            mediaPlayer = null
        }
    }
}
