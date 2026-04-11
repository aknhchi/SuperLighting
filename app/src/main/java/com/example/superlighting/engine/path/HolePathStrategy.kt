package com.example.superlighting.engine.path

import android.graphics.Path
import android.graphics.RectF
import com.example.superlighting.engine.EdgeLightingConfig
import kotlin.math.min

class HolePathStrategy : BorderPathProvider {
    override fun buildPath(params: BorderShapeParams): Path {
        val path = Path()
        val rect = params.borderRect
        val tlR = params.topLeftRadius
        val trR = params.topRightRadius
        val brR = params.bottomRightRadius
        val blR = params.bottomLeftRadius

        val top = rect.top
        val bottom = rect.bottom
        val left = rect.left
        val right = rect.right

        val holeCx = left + rect.width() * params.holePosH
        val holeCy = if (params.notchType == EdgeLightingConfig.NOTCH_TYPE_INFINITY) {
            top + rect.height() * params.holePosV.coerceIn(0f, 0.15f)
        } else {
            top
        }

        // Safety clamp for top radius
        val holeLeftMax = if (params.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE) {
            holeCx - params.holeRadiusPx
        } else {
            holeCx - params.holeWidthPx / 2f
        }
        
        val holeRightMin = if (params.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE) {
            holeCx + params.holeRadiusPx
        } else {
            holeCx + params.holeWidthPx / 2f
        }

        // We clamp top radii so they don't bleed into the hole area
        val maxLeftCorner = (holeLeftMax - left).coerceAtLeast(0f)
        val maxRightCorner = (right - holeRightMin).coerceAtLeast(0f)
        val safeTlR = tlR.coerceAtMost(maxLeftCorner)
        val safeTrR = trR.coerceAtMost(maxRightCorner)

        path.moveTo(left + safeTlR, top)

        if (params.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE) {
            val r = params.holeRadiusPx
            val holeLeft = holeCx - r
            val holeRight = holeCx + r

            path.lineTo(holeLeft, top)
            path.arcTo(RectF(holeLeft, holeCy - r, holeRight, holeCy + r), 180f, -180f, false)
            path.lineTo(holeRight, top)
        } else {
            val halfW = params.holeWidthPx / 2f
            val halfL = params.holeLengthPx / 2f
            val cr = params.holeCornerPx.coerceAtMost(min(halfW, halfL))
            
            val holeLeft = holeCx - halfW
            val holeRight = holeCx + halfW
            val holeBottom = holeCy + halfL

            path.lineTo(holeLeft, top)
            path.lineTo(holeLeft, holeBottom - cr)
            path.quadTo(holeLeft, holeBottom, holeLeft + cr, holeBottom)
            
            path.lineTo(holeRight - cr, holeBottom)
            path.quadTo(holeRight, holeBottom, holeRight, holeBottom - cr)
            
            path.lineTo(holeRight, top)
        }
        
        // --- Corners with arcTo ---
        path.lineTo(right - safeTrR, top)
        if (safeTrR > 0) {
            path.arcTo(RectF(right - safeTrR * 2, top, right, top + safeTrR * 2), 270f, 90f, false)
        } else {
            path.lineTo(right, top)
        }
        
        path.lineTo(right, bottom - brR)
        if (brR > 0) {
            path.arcTo(RectF(right - brR * 2, bottom - brR * 2, right, bottom), 0f, 90f, false)
        } else {
            path.lineTo(right, bottom)
        }
        
        path.lineTo(left + blR, bottom)
        if (blR > 0) {
            path.arcTo(RectF(left, bottom - blR * 2, left + blR * 2, bottom), 90f, 90f, false)
        } else {
            path.lineTo(left, bottom)
        }
        
        path.lineTo(left, top + safeTlR)
        if (safeTlR > 0) {
            path.arcTo(RectF(left, top, left + safeTlR * 2, top + safeTlR * 2), 180f, 90f, false)
        } else {
            path.lineTo(left, top)
        }

        path.close()
        return path
    }
}
