package com.example.superlighting.engine.path

import android.graphics.Path

class FullPathStrategy : BorderPathProvider {
    override fun buildPath(params: BorderShapeParams): Path {
        val path = Path()
        val cornerRadii = FloatArray(8).apply {
            this[0] = params.topLeftRadius
            this[1] = params.topLeftRadius
            this[2] = params.topRightRadius
            this[3] = params.topRightRadius
            this[4] = params.bottomRightRadius
            this[5] = params.bottomRightRadius
            this[6] = params.bottomLeftRadius
            this[7] = params.bottomLeftRadius
        }
        path.addRoundRect(params.borderRect, cornerRadii, Path.Direction.CW)
        return path
    }
}
