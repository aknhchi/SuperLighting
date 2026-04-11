package com.example.superlighting.engine.path

import android.graphics.Path
import android.graphics.RectF

class NotchPathStrategy : BorderPathProvider {
    override fun buildPath(params: BorderShapeParams): Path {
        val path = Path()
        val rect = params.borderRect
        val tlR = params.topLeftRadius
        val trR = params.topRightRadius
        val brR = params.bottomRightRadius
        val blR = params.bottomLeftRadius

        val cx = rect.centerX()
        val top = rect.top
        val bottom = rect.bottom
        val left = rect.left
        val right = rect.right

        val halfTop = params.notchWidthTopPx / 2f
        val halfBottom = params.notchWidthBottomPx / 2f
        val notchBottom = top + params.notchHeightPx
        val rTop = params.notchRadiusTopPx.coerceAtMost(halfTop)
        val rBot = params.notchRadiusBottomPx.coerceAtMost(halfBottom)

        // Safety clamp for top radii so they don't overlap with the notch
        val maxLeftCornerForNotch = cx - halfTop - rTop - left
        val safeTlR = tlR.coerceAtMost(maxLeftCornerForNotch.coerceAtLeast(0f))
        
        val maxRightCornerForNotch = right - (cx + halfTop + rTop)
        val safeTrR = trR.coerceAtMost(maxRightCornerForNotch.coerceAtLeast(0f))

        path.moveTo(left + safeTlR, top)
        
        // --- Notch ---
        path.lineTo(cx - halfTop - rTop, top)
        path.quadTo(cx - halfTop, top, cx - halfBottom, notchBottom - rBot)
        path.quadTo(cx - halfBottom, notchBottom, cx - halfBottom + rBot, notchBottom)
        path.lineTo(cx + halfBottom - rBot, notchBottom)
        path.quadTo(cx + halfBottom, notchBottom, cx + halfBottom, notchBottom - rBot)
        path.quadTo(cx + halfTop, top, cx + halfTop + rTop, top)
        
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
