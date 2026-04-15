package com.example.superlighting.ui.customize.adapter

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.ui.customize.CustomizeAction

class ColorPresetAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : RecyclerView.Adapter<ColorPresetAdapter.VH>() {

    private var presets: List<EdgePreset> = emptyList()
    private var selectedPresetId: Int = 0

    fun update(presets: List<EdgePreset>, selected: Int) {
        this.presets = presets
        this.selectedPresetId = selected
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = presets.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_color_preset, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val preset = presets[position]
        val isSelected = preset.id == selectedPresetId

        holder.itemContainer.setBackgroundResource(
            if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
        )

        renderPresetDots(holder.layoutColors, preset.colors)

        holder.itemRoot.setOnClickListener {
            onAction(CustomizeAction.SelectColorPreset(preset.id))
        }
    }

    private fun renderPresetDots(dotContainer: FrameLayout, colors: List<Int>) {
        dotContainer.removeAllViews()
        if (colors.isEmpty()) return

        val density = dotContainer.context.resources.displayMetrics.density
        val dotSize = (9f * density).toInt().coerceAtLeast(1)
        val inset = (1f * density).toInt().coerceAtLeast(1)
        val visibleColors = colors.take(4)

        when (visibleColors.size) {
            1 -> {
                dotContainer.addView(createColorDot(dotContainer, visibleColors[0], dotSize, Gravity.CENTER))
            }

            2 -> {
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[0],
                        size = dotSize,
                        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                        topMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[1],
                        size = dotSize,
                        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
                        bottomMargin = inset
                    )
                )
            }

            3 -> {
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[0],
                        size = dotSize,
                        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                        topMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[1],
                        size = dotSize,
                        gravity = Gravity.BOTTOM or Gravity.START,
                        leftMargin = inset,
                        bottomMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[2],
                        size = dotSize,
                        gravity = Gravity.BOTTOM or Gravity.END,
                        rightMargin = inset,
                        bottomMargin = inset
                    )
                )
            }

            else -> {
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[0],
                        size = dotSize,
                        gravity = Gravity.TOP or Gravity.START,
                        leftMargin = inset,
                        topMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[1],
                        size = dotSize,
                        gravity = Gravity.TOP or Gravity.END,
                        rightMargin = inset,
                        topMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[2],
                        size = dotSize,
                        gravity = Gravity.BOTTOM or Gravity.START,
                        leftMargin = inset,
                        bottomMargin = inset
                    )
                )
                dotContainer.addView(
                    createColorDot(
                        dotContainer = dotContainer,
                        color = visibleColors[3],
                        size = dotSize,
                        gravity = Gravity.BOTTOM or Gravity.END,
                        rightMargin = inset,
                        bottomMargin = inset
                    )
                )
            }
        }
    }

    private fun createColorDot(
        dotContainer: FrameLayout,
        color: Int,
        size: Int,
        gravity: Int,
        leftMargin: Int = 0,
        topMargin: Int = 0,
        rightMargin: Int = 0,
        bottomMargin: Int = 0
    ): View {
        return View(dotContainer.context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            layoutParams = FrameLayout.LayoutParams(size, size).apply {
                this.gravity = gravity
                setMargins(leftMargin, topMargin, rightMargin, bottomMargin)
            }
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val itemRoot: View = view.findViewById(R.id.itemRoot)
        val itemContainer: FrameLayout = view.findViewById(R.id.itemContainer)
        val layoutColors: FrameLayout = view.findViewById(R.id.layoutColors)
    }
}
