package com.example.superlighting.ui.customize.section

import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import com.example.superlighting.R
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction

class AnimSliderSectionDelegate(
    private val itemView: View,
    private val onAction: (CustomizeAction) -> Unit
) {

    private val seekSpeed: SeekBar = itemView.findViewById(R.id.seekAnimSpeed)
    private val seekBorder: SeekBar = itemView.findViewById(R.id.seekBorderSize)
    private val seekEdgeInset: SeekBar = itemView.findViewById(R.id.seekEdgeInset)
    private val seekInnerRadius: SeekBar = itemView.findViewById(R.id.seekInnerRadius)
    private val seekOuterRadius: SeekBar = itemView.findViewById(R.id.seekOuterRadius)

    private val tvSpeedValue: TextView = itemView.findViewById(R.id.tvAnimSpeedValue)
    private val tvBorderValue: TextView = itemView.findViewById(R.id.tvBorderSizeValue)
    private val tvEdgeInsetValue: TextView = itemView.findViewById(R.id.tvEdgeInsetValue)
    private val tvInnerRadiusValue: TextView = itemView.findViewById(R.id.tvInnerRadiusValue)
    private val tvOuterRadiusValue: TextView = itemView.findViewById(R.id.tvOuterRadiusValue)

    fun bind(config: EdgeLightingConfig) {
        bindVisualState(config)

        seekSpeed.setOnSeekListener { progress ->
            val reversedProgress = 100 - progress
            val value = mapFromProgress(
                reversedProgress,
                EdgeLightingConfig.MIN_ANIMATION_DURATION.toFloat(),
                EdgeLightingConfig.MAX_ANIMATION_DURATION.toFloat()
            )
            tvSpeedValue.text = formatDuration(value.toLong())
            onAction(CustomizeAction.ChangeAnimSpeed(value))
        }

        seekBorder.setOnSeekListener { progress ->
            val value = mapFromProgress(
                progress,
                EdgeLightingConfig.MIN_BORDER_WIDTH,
                EdgeLightingConfig.MAX_BORDER_WIDTH
            )
            tvBorderValue.text = formatDp(value)
            onAction(CustomizeAction.ChangeBorderSize(value))
        }

        seekEdgeInset.setOnSeekListener { progress ->
            val value = mapFromProgress(
                progress,
                EdgeLightingConfig.MIN_EDGE_INSET,
                EdgeLightingConfig.MAX_EDGE_INSET
            )
            tvEdgeInsetValue.text = formatDp(value)
            onAction(CustomizeAction.ChangeEdgeInset(value))
        }

        seekInnerRadius.setOnSeekListener { progress ->
            val value = mapFromProgress(
                progress,
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
            tvInnerRadiusValue.text = formatDp(value)
            onAction(CustomizeAction.ChangeInnerRadius(value))
        }

        seekOuterRadius.setOnSeekListener { progress ->
            val value = mapFromProgress(
                progress,
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
            tvOuterRadiusValue.text = formatDp(value)
            onAction(CustomizeAction.ChangeOuterRadius(value))
        }
    }

    fun bindVisualState(config: EdgeLightingConfig) {
        tvSpeedValue.text = formatDuration(config.animationDuration)
        tvBorderValue.text = formatDp(config.borderWidth)
        tvEdgeInsetValue.text = formatDp(config.edgeInset)
        tvInnerRadiusValue.text = formatDp(config.innerCornerRadius)
        tvOuterRadiusValue.text = formatDp(config.outerCornerRadius)

        val speedProg = 100 - mapToProgress(
            config.animationDuration.toFloat(),
            EdgeLightingConfig.MIN_ANIMATION_DURATION.toFloat(),
            EdgeLightingConfig.MAX_ANIMATION_DURATION.toFloat()
        )
        val borderProg = mapToProgress(
            config.borderWidth,
            EdgeLightingConfig.MIN_BORDER_WIDTH,
            EdgeLightingConfig.MAX_BORDER_WIDTH
        )
        val edgeInsetProg = mapToProgress(
            config.edgeInset,
            EdgeLightingConfig.MIN_EDGE_INSET,
            EdgeLightingConfig.MAX_EDGE_INSET
        )
        val innerRadiusProg = mapToProgress(
            config.innerCornerRadius,
            EdgeLightingConfig.MIN_CORNER_RADIUS,
            EdgeLightingConfig.MAX_CORNER_RADIUS
        )
        val outerRadiusProg = mapToProgress(
            config.outerCornerRadius,
            EdgeLightingConfig.MIN_CORNER_RADIUS,
            EdgeLightingConfig.MAX_CORNER_RADIUS
        )

        if (seekSpeed.progress != speedProg) seekSpeed.progress = speedProg
        if (seekBorder.progress != borderProg) seekBorder.progress = borderProg
        if (seekEdgeInset.progress != edgeInsetProg) seekEdgeInset.progress = edgeInsetProg
        if (seekInnerRadius.progress != innerRadiusProg) seekInnerRadius.progress = innerRadiusProg
        if (seekOuterRadius.progress != outerRadiusProg) seekOuterRadius.progress = outerRadiusProg
    }

    private fun mapToProgress(value: Float, min: Float, max: Float): Int {
        return ((value - min) / (max - min) * 100).toInt().coerceIn(0, 100)
    }

    private fun mapFromProgress(progress: Int, min: Float, max: Float): Float {
        return min + (progress / 100f) * (max - min)
    }

    private fun formatDuration(durationMs: Long): String {
        return String.format("%.1fs", durationMs / 1000f)
    }

    private fun formatDp(value: Float): String {
        return String.format("%.0fdp", value)
    }

    private fun SeekBar.setOnSeekListener(onChange: (Int) -> Unit) {
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onChange(progress)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }
}
