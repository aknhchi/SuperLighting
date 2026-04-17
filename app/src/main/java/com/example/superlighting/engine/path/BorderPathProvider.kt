package com.example.superlighting.engine.path

import android.graphics.Path
import com.example.superlighting.engine.EdgeLightingConfig

interface BorderPathProvider {
    fun buildPath(params: BorderShapeParams): Path
    
    companion object {
        fun getPath(params: BorderShapeParams): Path {
            val strategy = when {
                !params.notchEnabled || params.notchType == EdgeLightingConfig.NOTCH_TYPE_FULL -> FullPathStrategy()
                params.notchType == EdgeLightingConfig.NOTCH_TYPE_NOTCH -> NotchPathStrategy()
                params.notchType == EdgeLightingConfig.NOTCH_TYPE_HOLE -> HolePathStrategy()
                params.notchType == EdgeLightingConfig.NOTCH_TYPE_INFINITY -> InfinityPathStrategy()
                else -> FullPathStrategy()
            }
            return strategy.buildPath(params)
        }
    }
}
