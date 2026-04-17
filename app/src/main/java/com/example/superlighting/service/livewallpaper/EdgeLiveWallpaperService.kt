package com.example.superlighting.service.livewallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.PorterDuff
import android.graphics.Shader
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.example.superlighting.domain.model.LiveWallpaperSource
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.domain.repository.LiveWallpaperSourceRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.animation.EdgeAnimationFactory
import com.example.superlighting.engine.animation.EdgeAnimationStrategy
import com.example.superlighting.engine.path.BorderPathProvider
import com.example.superlighting.engine.path.BorderShapeParams
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

@AndroidEntryPoint
class EdgeLiveWallpaperService : WallpaperService() {

    @Inject
    lateinit var liveWallpaperSourceRepository: LiveWallpaperSourceRepository

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    override fun onCreateEngine(): Engine {
        return EdgeLiveWallpaperEngine()
    }

    inner class EdgeLiveWallpaperEngine : Engine() {
        private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val mainHandler = Handler(Looper.getMainLooper())

        private val surfaceEdgePainter = EdgeLightingFramePainter(this@EdgeLiveWallpaperService)

        private var backgroundBitmap: Bitmap? = null

        private var sourceObserveJob: Job? = null
        private var edgeConfigJob: Job? = null

        private var currentSource: LiveWallpaperSource = LiveWallpaperSource()
        private var isVisibleToUser = false
        private var surfaceWidth = 0
        private var surfaceHeight = 0

        private val frameRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (isVisibleToUser) {
                    mainHandler.postDelayed(this, FRAME_DELAY_MS)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            observeEdgeConfig()
            observeLiveWallpaperSource()
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            surfaceEdgePainter.onSizeChanged(width, height)
            renderCurrentSource()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            isVisibleToUser = visible
            if (visible) {
                startFrameLoop()
            } else {
                stopFrameLoop()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            stopFrameLoop()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            sourceObserveJob?.cancel()
            sourceObserveJob = null
            edgeConfigJob?.cancel()
            edgeConfigJob = null
            stopFrameLoop()
            surfaceEdgePainter.release()
            backgroundBitmap = null
            scope.cancel()
            super.onDestroy()
        }

        private fun observeLiveWallpaperSource() {
            sourceObserveJob?.cancel()
            sourceObserveJob = scope.launch {
                liveWallpaperSourceRepository.getLiveWallpaperSource().collectLatest { source ->
                    currentSource = source
                    renderCurrentSource()
                }
            }
        }

        private fun observeEdgeConfig() {
            edgeConfigJob?.cancel()
            edgeConfigJob = scope.launch {
                edgeConfigRepository.getEdgeConfig().collectLatest { config ->
                    surfaceEdgePainter.updateConfig(config)
                    if (isVisibleToUser) {
                        drawFrame()
                    }
                }
            }
        }

        private fun renderCurrentSource() {
            val source = currentSource.source
            if (source.isBlank()) {
                clearSurface()
                stopFrameLoop()
                backgroundBitmap = null
                return
            }

            scope.launch {
                backgroundBitmap = loadBitmap(source)
                if (isVisibleToUser) {
                    startFrameLoop()
                }
            }
        }

        private suspend fun loadBitmap(source: String): Bitmap? = withContext(Dispatchers.IO) {
            if (source.startsWith("http://", ignoreCase = true) ||
                source.startsWith("https://", ignoreCase = true)
            ) {
                val request = ImageRequest.Builder(applicationContext)
                    .data(source)
                    .build()
                val result = applicationContext.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bmp = result.image.asDrawable(applicationContext.resources).toBitmap()
                    if (bmp.config == Bitmap.Config.HARDWARE) {
                        return@withContext bmp.copy(Bitmap.Config.ARGB_8888, false)
                    }
                    return@withContext bmp
                } else if (result is coil3.request.ErrorResult) {
                    Timber.e(result.throwable, "Coil failed to load: $source")
                }
                return@withContext null
            }
            val bytes = loadBytes(source) ?: return@withContext null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }

        private fun startFrameLoop() {
            if (!isVisibleToUser) return
            stopFrameLoop()
            mainHandler.post(frameRunnable)
        }

        private fun stopFrameLoop() {
            mainHandler.removeCallbacks(frameRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            val width = surfaceWidth
            val height = surfaceHeight
            if (width <= 0 || height <= 0) return

            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas == null) return
                canvas.drawColor(Color.BLACK)

                backgroundBitmap?.let { bitmap ->
                    drawBitmapContent(canvas, bitmap, width, height)
                }

                surfaceEdgePainter.draw(canvas, SystemClock.uptimeMillis())
            } catch (throwable: Throwable) {
                Timber.e(throwable, "Failed to draw live wallpaper frame")
            } finally {
                canvas?.let {
                    runCatching { holder.unlockCanvasAndPost(it) }
                }
            }
        }

        private fun drawBitmapContent(
            canvas: Canvas,
            bitmap: Bitmap,
            width: Int,
            height: Int
        ) {
            val scale = maxOf(
                width.toFloat() / bitmap.width.toFloat(),
                height.toFloat() / bitmap.height.toFloat()
            )
            val drawWidth = bitmap.width * scale
            val drawHeight = bitmap.height * scale
            val left = (width - drawWidth) / 2f
            val top = (height - drawHeight) / 2f

            canvas.save()
            canvas.translate(left, top)
            canvas.scale(scale, scale)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            canvas.restore()
        }

        private fun clearSurface() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                canvas?.drawColor(Color.BLACK)
            } catch (throwable: Throwable) {
                Timber.e(throwable, "Failed to clear live wallpaper surface")
            } finally {
                canvas?.let {
                    runCatching { holder.unlockCanvasAndPost(it) }
                }
            }
        }

        private suspend fun loadBytes(source: String): ByteArray? = withContext(Dispatchers.IO) {
            val uri = source.toUri()
            val stream: InputStream? = when {
                uri.scheme.equals("content", ignoreCase = true) ||
                    uri.scheme.equals("file", ignoreCase = true) -> {
                    applicationContext.contentResolver.openInputStream(uri)
                }

                else -> {
                    runCatching {
                        applicationContext.contentResolver.openInputStream(Uri.fromFile(File(source)))
                    }.getOrNull()
                }
            }
            return@withContext stream.use { input -> input?.readBytes() }
        }

        private fun String.toUri(): Uri {
            val parsed = Uri.parse(this)
            return if (parsed.scheme.isNullOrBlank()) {
                Uri.fromFile(File(this))
            } else {
                parsed
            }
        }
    }

    private class EdgeLightingFramePainter(
        private val service: WallpaperService
    ) {
        private val density = service.resources.displayMetrics.density

        private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val composedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val iconAlphaPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val matrix = Matrix()
        private val borderRect = RectF()
        private val borderPath = Path()
        private val layerBounds = RectF()
        private val pathMeasure = PathMeasure()
        private val iconPos = FloatArray(2)
        private val iconTan = FloatArray(2)

        private var width: Int = 0
        private var height: Int = 0
        private var config: EdgeLightingConfig = EdgeLightingConfig()
        private var strategy: EdgeAnimationStrategy = EdgeAnimationFactory.create(config.animDirection)
        private var shader: Shader? = null
        private var animationStartMs: Long = SystemClock.uptimeMillis()

        private var borderStyleResId: Int = 0
        private var borderStyleBitmap: Bitmap? = null

        private var iconCacheBitmap: Bitmap? = null
        private var iconCacheCanvas: Canvas? = null
        private var iconBitmapShader: BitmapShader? = null
        private var iconCacheDirty: Boolean = true

        private var iconSizePx: Int = resolveIconSizePx(config.borderWidth)
        private var iconSpacingPx: Int = resolveIconSpacingPx(iconSizePx)

        @Synchronized
        fun updateConfig(newConfig: EdgeLightingConfig) {
            val directionChanged = config.animDirection != newConfig.animDirection

            val newIconSizePx = resolveIconSizePx(newConfig.borderWidth)
            val newIconSpacingPx = resolveIconSpacingPx(newIconSizePx)
            val iconScaleChanged = newIconSizePx != iconSizePx || newIconSpacingPx != iconSpacingPx
            iconSizePx = newIconSizePx
            iconSpacingPx = newIconSpacingPx

            val styleChanged = updateBorderStyleDrawable(
                resId = newConfig.borderStyleDrawableResId,
                forceReload = iconScaleChanged && newConfig.borderStyleDrawableResId != 0
            )

            config = newConfig
            if (directionChanged) {
                strategy = EdgeAnimationFactory.create(newConfig.animDirection)
                animationStartMs = SystemClock.uptimeMillis()
            }

            if (styleChanged || iconScaleChanged) {
                iconCacheDirty = true
            }

            rebuildPath()
            rebuildShader()
        }

        @Synchronized
        fun onSizeChanged(newWidth: Int, newHeight: Int) {
            if (newWidth <= 0 || newHeight <= 0) return
            if (width == newWidth && height == newHeight) return

            width = newWidth
            height = newHeight
            layerBounds.set(0f, 0f, width.toFloat(), height.toFloat())
            ensureIconCache()
            iconCacheDirty = true
            rebuildPath()
            rebuildShader()
        }

        @Synchronized
        fun draw(canvas: Canvas, nowMs: Long) {
            if (canvas.width <= 0 || canvas.height <= 0) return
            if (width != canvas.width || height != canvas.height) {
                onSizeChanged(canvas.width, canvas.height)
            }

            val activeShader = shader ?: return
            val duration = config.animationDuration.coerceAtLeast(1L)
            val progress = ((nowMs - animationStartMs) % duration).toFloat() / duration.toFloat()

            strategy.apply(
                shader = activeShader,
                matrix = matrix,
                progress = progress,
                width = width.toFloat(),
                height = height.toFloat()
            )
            edgePaint.shader = activeShader
            val alpha = strategy.resolveAlpha(progress)
            edgePaint.alpha = alpha

            if (hasBorderStyle) {
                drawGradientTintedIcons(canvas, activeShader, alpha)
            } else {
                canvas.drawPath(borderPath, edgePaint)
            }
        }

        @Synchronized
        fun release() {
            borderStyleBitmap?.recycle()
            borderStyleBitmap = null
            clearIconCache()
        }

        private fun rebuildShader() {
            if (width <= 0 || height <= 0) {
                shader = null
                return
            }
            shader = strategy.createShader(
                width = width.toFloat(),
                height = height.toFloat(),
                colors = config.colors.toIntArray()
            )
            edgePaint.strokeWidth = config.borderWidth.dp()
        }

        private fun rebuildPath() {
            if (width <= 0 || height <= 0) {
                borderPath.reset()
                return
            }

            val borderWidthPx = config.borderWidth.dp()
            val edgeInsetPx = config.edgeInset.dp()
            val innerCornerRadiusPx = config.innerCornerRadius.dp()
            val outerCornerRadiusPx = config.outerCornerRadius.dp()
            val centerCornerRadiusPx = (innerCornerRadiusPx + outerCornerRadiusPx) / 2f

            val halfStroke = borderWidthPx / 2f
            val maxInset = ((minOf(width.toFloat(), height.toFloat()) - borderWidthPx) / 2f - 1f)
                .coerceAtLeast(0f)
            val appliedInset = edgeInsetPx.coerceIn(0f, maxInset)

            borderRect.set(
                halfStroke + appliedInset,
                halfStroke + appliedInset,
                width - halfStroke - appliedInset,
                height - halfStroke - appliedInset
            )

            val maxCornerRadius = minOf(borderRect.width(), borderRect.height()) / 2f
            val cornerRadius = centerCornerRadiusPx.coerceIn(0f, maxCornerRadius)

            val params = BorderShapeParams(
                borderRect = borderRect,
                topLeftRadius = cornerRadius,
                topRightRadius = cornerRadius,
                bottomRightRadius = cornerRadius,
                bottomLeftRadius = cornerRadius,
                notchEnabled = config.notchEnabled,
                notchType = config.notchType,
                notchWidthTopPx = config.notchWidthTop.dp(),
                notchWidthBottomPx = config.notchWidthBottom.dp(),
                notchHeightPx = config.notchHeight.dp(),
                notchRadiusTopPx = config.notchRadiusTop.dp(),
                notchRadiusBottomPx = config.notchRadiusBottom.dp(),
                holeShape = config.holeShape,
                holePosH = config.holePosH,
                holePosV = config.holePosV,
                holeRadiusPx = config.holeRadius.dp(),
                holeWidthPx = config.holeWidth.dp(),
                holeLengthPx = config.holeLength.dp(),
                holeCornerPx = config.holeCorner.dp(),
                infinityShape = config.infinityShape,
                infinityWidthPx = config.infinityWidth.dp(),
                infinityHeightPx = config.infinityHeight.dp(),
                infinityRadiusTopPx = config.infinityRadiusTop.dp(),
                infinityRadiusBottomPx = config.infinityRadiusBottom.dp()
            )

            borderPath.reset()
            borderPath.addPath(BorderPathProvider.getPath(params))
            edgePaint.strokeWidth = borderWidthPx
            iconCacheDirty = true
        }

        private fun drawGradientTintedIcons(
            canvas: Canvas,
            gradientShader: Shader,
            alpha: Int
        ) {
            val bitmap = borderStyleBitmap ?: return
            ensureIconCache()
            rebuildIconCache(bitmap)

            val alphaShader = iconBitmapShader
            if (alphaShader == null) {
                drawBorderStyleFallback(canvas, bitmap, alpha)
                return
            }

            runCatching {
                composedPaint.shader = ComposeShader(alphaShader, gradientShader, PorterDuff.Mode.SRC_IN)
                composedPaint.alpha = alpha
                canvas.drawRect(layerBounds, composedPaint)
            }.onFailure {
                drawBorderStyleFallback(canvas, bitmap, alpha)
            }
        }

        private fun drawBorderStyleFallback(
            canvas: Canvas,
            bitmap: Bitmap,
            alpha: Int
        ) {
            pathMeasure.setPath(borderPath, true)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = alpha
            }
            val halfIcon = bitmap.width / 2f
            val spacingPx = iconSpacingPx.toFloat().coerceAtLeast(1f)
            var hasAnyContour = false
            do {
                val pathLength = pathMeasure.length
                if (pathLength <= 0f) continue
                hasAnyContour = true

                var distance = spacingPx / 2f
                while (distance < pathLength) {
                    pathMeasure.getPosTan(distance, iconPos, iconTan)
                    val angleDeg = Math.toDegrees(
                        kotlin.math.atan2(iconTan[1].toDouble(), iconTan[0].toDouble())
                    ).toFloat()

                    canvas.save()
                    canvas.translate(iconPos[0], iconPos[1])
                    canvas.rotate(angleDeg + 90f)
                    canvas.drawBitmap(bitmap, -halfIcon, -halfIcon, paint)
                    canvas.restore()
                    distance += spacingPx
                }
            } while (pathMeasure.nextContour())

            if (!hasAnyContour) return
        }

        private fun ensureIconCache() {
            if (!hasBorderStyle || width <= 0 || height <= 0) {
                clearIconCache()
                return
            }
            if (iconCacheBitmap?.width == width && iconCacheBitmap?.height == height && iconCacheCanvas != null) {
                return
            }

            clearIconCache()
            iconCacheBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            iconCacheCanvas = Canvas(iconCacheBitmap!!)
            iconCacheDirty = true
            iconBitmapShader = null
        }

        private fun rebuildIconCache(bitmap: Bitmap) {
            if (!iconCacheDirty) return
            val cacheBitmap = iconCacheBitmap ?: return
            val cacheCanvas = iconCacheCanvas ?: return

            cacheBitmap.eraseColor(0)
            pathMeasure.setPath(borderPath, true)
            val spacingPx = iconSpacingPx.toFloat().coerceAtLeast(1f)
            val halfIcon = bitmap.width / 2f
            var hasAnyContour = false

            do {
                val pathLength = pathMeasure.length
                if (pathLength <= 0f) continue
                hasAnyContour = true

                var distance = spacingPx / 2f
                while (distance < pathLength) {
                    pathMeasure.getPosTan(distance, iconPos, iconTan)
                    val angleDeg = Math.toDegrees(
                        kotlin.math.atan2(iconTan[1].toDouble(), iconTan[0].toDouble())
                    ).toFloat()

                    cacheCanvas.save()
                    cacheCanvas.translate(iconPos[0], iconPos[1])
                    cacheCanvas.rotate(angleDeg + 90f)
                    cacheCanvas.drawBitmap(bitmap, -halfIcon, -halfIcon, iconAlphaPaint)
                    cacheCanvas.restore()
                    distance += spacingPx
                }
            } while (pathMeasure.nextContour())

            if (!hasAnyContour) {
                iconBitmapShader = null
                iconCacheDirty = false
                return
            }

            iconBitmapShader = BitmapShader(
                cacheBitmap,
                Shader.TileMode.CLAMP,
                Shader.TileMode.CLAMP
            )
            iconCacheDirty = false
        }

        private fun clearIconCache() {
            iconCacheBitmap?.recycle()
            iconCacheBitmap = null
            iconCacheCanvas = null
            iconBitmapShader = null
        }

        private fun updateBorderStyleDrawable(
            resId: Int,
            forceReload: Boolean = false
        ): Boolean {
            if (!forceReload && borderStyleResId == resId) return false

            borderStyleResId = resId
            borderStyleBitmap?.recycle()
            borderStyleBitmap = null

            if (resId != 0) {
                borderStyleBitmap = loadDrawableBitmap(resId, iconSizePx)
            }
            return true
        }

        private fun loadDrawableBitmap(resId: Int, sizePx: Int): Bitmap? {
            return runCatching {
                AppCompatResources.getDrawable(service, resId)?.toBitmap(sizePx, sizePx)
            }.getOrNull()
        }

        private fun resolveIconSizePx(borderWidthDp: Float): Int {
            val scaledDp = ICON_BASE_SIZE_DP * (borderWidthDp / EdgeLightingConfig.DEFAULT_BORDER_WIDTH)
            return scaledDp
                .coerceIn(ICON_MIN_SIZE_DP, ICON_MAX_SIZE_DP)
                .dp()
                .toInt()
                .coerceAtLeast(1)
        }

        private fun resolveIconSpacingPx(iconSizePx: Int): Int {
            return (iconSizePx * ICON_SPACING_FACTOR)
                .toInt()
                .coerceAtLeast(iconSizePx + 2)
        }

        private val hasBorderStyle: Boolean
            get() = borderStyleBitmap != null

        private fun Float.dp(): Float = this * density

        companion object {
            private const val ICON_BASE_SIZE_DP = 24f
            private const val ICON_MIN_SIZE_DP = 12f
            private const val ICON_MAX_SIZE_DP = 72f
            private const val ICON_SPACING_FACTOR = 1.5f
        }
    }
    companion object {
        private const val FRAME_DELAY_MS = 16L
    }
}
