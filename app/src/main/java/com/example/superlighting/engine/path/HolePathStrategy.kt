package com.example.superlighting.engine.path

import android.graphics.Path
import android.graphics.RectF
import com.example.superlighting.engine.EdgeLightingConfig
import kotlin.math.min

class HolePathStrategy : BorderPathProvider {
    override fun buildPath(params: BorderShapeParams): Path {
        val path = Path()
        val rect = params.borderRect
        val cornerRadii = floatArrayOf(
            params.topLeftRadius, params.topLeftRadius,
            params.topRightRadius, params.topRightRadius,
            params.bottomRightRadius, params.bottomRightRadius,
            params.bottomLeftRadius, params.bottomLeftRadius
        )
        path.addRoundRect(rect, cornerRadii, Path.Direction.CW)

        val posH = params.holePosH.coerceIn(0f, 1f)
        val posV = params.holePosV.coerceIn(0f, 1f)

        if (params.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE) {
            val maxRadius = min(rect.width(), rect.height()) / 3f
            val radius = params.holeRadiusPx.coerceIn(MIN_HOLE_SIZE_PX, maxRadius.coerceAtLeast(MIN_HOLE_SIZE_PX))

            val cx = (rect.left + rect.width() * posH)
                .coerceIn(rect.left + radius, rect.right - radius)
            val cy = (rect.top + rect.height() * posV)
                .coerceIn(rect.top + radius, rect.bottom - radius)

            path.addCircle(cx, cy, radius, Path.Direction.CW)
        } else {
            val maxWidth = (rect.width() / 2f).coerceAtLeast(MIN_HOLE_SIZE_PX)
            val maxLength = (rect.height() / 2f).coerceAtLeast(MIN_HOLE_SIZE_PX)
            val width = params.holeWidthPx.coerceIn(MIN_HOLE_SIZE_PX, maxWidth)
            val length = params.holeLengthPx.coerceIn(MIN_HOLE_SIZE_PX, maxLength)

            val halfW = width / 2f
            val halfL = length / 2f

            val cx = (rect.left + rect.width() * posH)
                .coerceIn(rect.left + halfW, rect.right - halfW)
            val cy = (rect.top + rect.height() * posV)
                .coerceIn(rect.top + halfL, rect.bottom - halfL)

            val holeRect = RectF(cx - halfW, cy - halfL, cx + halfW, cy + halfL)
            val maxCorner = min(halfW, halfL)
            // Higher slider value = squarer corner; lower value = more rounded.
            val cornerRadius = (maxCorner - params.holeCornerPx).coerceIn(0f, maxCorner)
            path.addRoundRect(holeRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        return path
    }

    private companion object {
        private const val MIN_HOLE_SIZE_PX = 1f
    }
}
