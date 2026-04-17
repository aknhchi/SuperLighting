package com.example.superlighting.ui.customize.section

import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import com.example.superlighting.R
import com.example.superlighting.domain.model.NotchType
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction

/**
 * Delegate xử lý logic hiển thị section Notch.
 * – 4 mode: Full / Notch / Hole / Infinity
 * – Mỗi mode hiện slider riêng, đồng bộ cấu hình qua config flow
 */
class NotchSectionDelegate(
    private val itemView: View,
    private val onAction: (CustomizeAction) -> Unit
) {
    // Toggle switch
    private val switchNotch: ImageView =
        itemView.findViewById(R.id.switchNotch)

    // Type cards
    private val layoutTypes: LinearLayout = itemView.findViewById(R.id.layoutNotchTypes)

    // Notch-specific sliders
    private val groupNotch: View = itemView.findViewById(R.id.groupNotchSliders)
    private val seekWidthTop: SeekBar = itemView.findViewById(R.id.seekNotchWidthTop)
    private val seekWidthBottom: SeekBar = itemView.findViewById(R.id.seekNotchWidthBottom)
    private val seekHeight: SeekBar = itemView.findViewById(R.id.seekNotchHeight)
    private val seekRadTop: SeekBar = itemView.findViewById(R.id.seekNotchRadiusTop)
    private val seekRadBottom: SeekBar = itemView.findViewById(R.id.seekNotchRadiusBottom)

    // Hole sliders (only for HOLE mode now)
    private val groupHole: View = itemView.findViewById(R.id.groupHoleSliders)
    private val optionCircle: View = itemView.findViewById(R.id.optionCircle)
    private val optionRound: View = itemView.findViewById(R.id.optionRound)
    private val rbCircle: ImageView = itemView.findViewById(R.id.rbCircle)
    private val rbRound: ImageView = itemView.findViewById(R.id.rbRound)
    private val seekHolePosH: SeekBar = itemView.findViewById(R.id.seekHolePosH)
    private val seekHolePosV: SeekBar = itemView.findViewById(R.id.seekHolePosV)
    // Circle-only
    private val tvHoleRadiusLabel: View = itemView.findViewById(R.id.tvHoleRadiusLabel)
    private val seekHoleRadius: SeekBar = itemView.findViewById(R.id.seekHoleRadius)
    // Round-only
    private val tvHoleWidthLabel: View = itemView.findViewById(R.id.tvHoleWidthLabel)
    private val seekHoleWidth: SeekBar = itemView.findViewById(R.id.seekHoleWidth)
    private val tvHoleLengthLabel: View = itemView.findViewById(R.id.tvHoleLengthLabel)
    private val seekHoleLength: SeekBar = itemView.findViewById(R.id.seekHoleLength)
    private val tvHoleCornerLabel: View = itemView.findViewById(R.id.tvHoleCornerLabel)
    private val seekHoleCorner: SeekBar = itemView.findViewById(R.id.seekHoleCorner)

    // Infinity sliders
    private val groupInfinity: View = itemView.findViewById(R.id.groupInfinitySliders)
    private val optionInfinityU: View = itemView.findViewById(R.id.optionInfinityU)
    private val optionInfinityV: View = itemView.findViewById(R.id.optionInfinityV)
    private val rbInfinityU: ImageView = itemView.findViewById(R.id.rbInfinityU)
    private val rbInfinityV: ImageView = itemView.findViewById(R.id.rbInfinityV)
    private val seekInfinityWidth: SeekBar = itemView.findViewById(R.id.seekInfinityWidth)
    private val seekInfinityHeight: SeekBar = itemView.findViewById(R.id.seekInfinityHeight)
    private val seekInfinityRadiusTop: SeekBar = itemView.findViewById(R.id.seekInfinityRadiusTop)
    private val tvInfinityRadiusBottomLabel: View = itemView.findViewById(R.id.tvInfinityRadiusBottomLabel)
    private val seekInfinityRadiusBottom: SeekBar = itemView.findViewById(R.id.seekInfinityRadiusBottom)

    private companion object {
        val NOTCH_TYPE_ICONS = mapOf(
            NotchType.FULL to R.drawable.icon_enable_full,
            NotchType.NOTCH to R.drawable.icon_enable_notch,
            NotchType.HOLE to R.drawable.icon_enable_hole,
            NotchType.INFINITY to R.drawable.icon_enable_infinity
        )
        val NOTCH_TYPE_ICONS_SELECTED = mapOf(
            NotchType.FULL to R.drawable.icon_enable_full_true,
            NotchType.NOTCH to R.drawable.icon_enable_notch_true,
            NotchType.HOLE to R.drawable.icon_enable_hole_true,
            NotchType.INFINITY to R.drawable.icon_enable_infinity_true
        )
    }

    fun bind(config: EdgeLightingConfig) {
        bindSwitch(config)
        buildTypeCards(config)
        updateSliderVisibility(config)
        bindNotchSliders(config)
        bindHoleSliders(config)
        bindInfinitySliders(config)
    }

    // ======================== Interactions ========================

    private fun bindSwitch(config: EdgeLightingConfig) {
        val isEnabled = config.notchEnabled
        switchNotch.setImageResource(
            if (isEnabled) {
                R.drawable.ic_swich_true
            } else {
                R.drawable.ic_swich_false
            }
        )
        switchNotch.setOnClickListener {
            onAction(CustomizeAction.ToggleNotch(!isEnabled))
        }
    }

    // ======================== Type cards ========================

    private fun buildTypeCards(config: EdgeLightingConfig) {
        if (layoutTypes.childCount == 0) {
            NotchType.entries.forEach { type ->
                layoutTypes.addView(createTypeCard(type))
            }
        }
        layoutTypes.children.forEachIndexed { i, child ->
            val type = NotchType.entries.getOrNull(i) ?: return@forEachIndexed
            val isSelected = type.key == config.notchType
            child.setBackgroundResource(
                if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
            )
            val iconView = (child as? LinearLayout)?.getChildAt(0) as? ImageView
            iconView?.setImageResource(getNotchTypeIconRes(type, isSelected))
        }
    }

    private fun createTypeCard(type: NotchType): View {
        val ctx = layoutTypes.context
        val dpToPx = ctx.resources.displayMetrics.density
        val padPx = (8 * dpToPx).toInt()

        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(padPx, padPx, padPx, padPx)
            background = ContextCompat.getDrawable(ctx, R.drawable.bg_item_default)
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ).apply { marginEnd = (6 * dpToPx).toInt() }
            setOnClickListener { onAction(CustomizeAction.SelectNotchType(type)) }

            // Icon
            val icon = ImageView(ctx).apply {
                val iconSize = (48 * dpToPx).toInt()
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                }
                setImageResource(NOTCH_TYPE_ICONS[type] ?: R.drawable.icon_enable_full)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            addView(icon)

            // Label
            val label = TextView(ctx).apply {
                text = when (type) {
                    NotchType.FULL -> ctx.getString(R.string.notch_full)
                    NotchType.NOTCH -> ctx.getString(R.string.notch_notch)
                    NotchType.HOLE -> ctx.getString(R.string.notch_hole)
                    NotchType.INFINITY -> ctx.getString(R.string.notch_infinity)
                }
                textSize = 9f
                setTextColor(ContextCompat.getColor(ctx, R.color.neutral_200))
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (4 * dpToPx).toInt()
                    gravity = Gravity.CENTER_HORIZONTAL
                }
            }
            addView(label)
        }
    }

    // ======================== Visibility ========================

    private fun updateSliderVisibility(config: EdgeLightingConfig) {
        val notchType = config.notchType
        val isCircle = config.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE

        // NOTCH mode → show notch sliders
        groupNotch.visibility = if (notchType == EdgeLightingConfig.NOTCH_TYPE_NOTCH) View.VISIBLE else View.GONE

        // HOLE mode only → show hole sliders (no longer shared with Infinity)
        val showHole = notchType == EdgeLightingConfig.NOTCH_TYPE_HOLE
        groupHole.visibility = if (showHole) View.VISIBLE else View.GONE

        if (showHole) {
            // Circle vs Round sub-controls
            tvHoleRadiusLabel.visibility = if (isCircle) View.VISIBLE else View.GONE
            seekHoleRadius.visibility = if (isCircle) View.VISIBLE else View.GONE
            tvHoleWidthLabel.visibility = if (!isCircle) View.VISIBLE else View.GONE
            seekHoleWidth.visibility = if (!isCircle) View.VISIBLE else View.GONE
            tvHoleLengthLabel.visibility = if (!isCircle) View.VISIBLE else View.GONE
            seekHoleLength.visibility = if (!isCircle) View.VISIBLE else View.GONE
            tvHoleCornerLabel.visibility = if (!isCircle) View.VISIBLE else View.GONE
            seekHoleCorner.visibility = if (!isCircle) View.VISIBLE else View.GONE
        }

        // INFINITY mode → show infinity sliders
        val showInfinity = notchType == EdgeLightingConfig.NOTCH_TYPE_INFINITY
        groupInfinity.visibility = if (showInfinity) View.VISIBLE else View.GONE

        if (showInfinity) {
            val isV = config.infinityShape == EdgeLightingConfig.INFINITY_SHAPE_V
            // Infinity radius bottom chỉ show khi chọn V
            tvInfinityRadiusBottomLabel.visibility = if (isV) View.VISIBLE else View.GONE
            seekInfinityRadiusBottom.visibility = if (isV) View.VISIBLE else View.GONE
        }
    }

    // ======================== Seekbar binding ========================

    private fun bindNotchSliders(config: EdgeLightingConfig) {
        bindSeekBar(seekWidthTop, config.notchWidthTop,
            EdgeLightingConfig.MIN_NOTCH_WIDTH, EdgeLightingConfig.MAX_NOTCH_WIDTH
        ) { onAction(CustomizeAction.ChangeNotchWidthTop(it)) }

        bindSeekBar(seekWidthBottom, config.notchWidthBottom,
            EdgeLightingConfig.MIN_NOTCH_WIDTH, EdgeLightingConfig.MAX_NOTCH_WIDTH
        ) { onAction(CustomizeAction.ChangeNotchWidthBottom(it)) }

        bindSeekBar(seekHeight, config.notchHeight,
            EdgeLightingConfig.MIN_NOTCH_HEIGHT, EdgeLightingConfig.MAX_NOTCH_HEIGHT
        ) { onAction(CustomizeAction.ChangeNotchHeight(it)) }

        bindSeekBar(seekRadTop, config.notchRadiusTop,
            EdgeLightingConfig.MIN_NOTCH_RADIUS, EdgeLightingConfig.MAX_NOTCH_RADIUS
        ) { onAction(CustomizeAction.ChangeNotchRadiusTop(it)) }

        bindSeekBar(seekRadBottom, config.notchRadiusBottom,
            EdgeLightingConfig.MIN_NOTCH_RADIUS, EdgeLightingConfig.MAX_NOTCH_RADIUS
        ) { onAction(CustomizeAction.ChangeNotchRadiusBottom(it)) }
    }

    private fun bindHoleSliders(config: EdgeLightingConfig) {
        val isCircle = config.holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE
        setRadioIcon(rbCircle, isCircle)
        setRadioIcon(rbRound, !isCircle)

        optionCircle.setOnClickListener {
            onAction(CustomizeAction.SelectHoleShape(EdgeLightingConfig.HOLE_SHAPE_CIRCLE))
        }
        optionRound.setOnClickListener {
            onAction(CustomizeAction.SelectHoleShape(EdgeLightingConfig.HOLE_SHAPE_ROUND))
        }

        bindSeekBar(seekHolePosH, config.holePosH,
            EdgeLightingConfig.MIN_HOLE_POS, EdgeLightingConfig.MAX_HOLE_POS
        ) { onAction(CustomizeAction.ChangeHolePosH(it)) }

        bindSeekBar(seekHolePosV, config.holePosV,
            EdgeLightingConfig.MIN_HOLE_POS, EdgeLightingConfig.MAX_HOLE_POS
        ) { onAction(CustomizeAction.ChangeHolePosV(it)) }

        bindSeekBar(seekHoleRadius, config.holeRadius,
            EdgeLightingConfig.MIN_HOLE_RADIUS, EdgeLightingConfig.MAX_HOLE_RADIUS
        ) { onAction(CustomizeAction.ChangeHoleRadius(it)) }

        bindSeekBar(seekHoleWidth, config.holeWidth,
            EdgeLightingConfig.MIN_HOLE_WIDTH, EdgeLightingConfig.MAX_HOLE_WIDTH
        ) { onAction(CustomizeAction.ChangeHoleWidth(it)) }

        bindSeekBar(seekHoleLength, config.holeLength,
            EdgeLightingConfig.MIN_HOLE_LENGTH, EdgeLightingConfig.MAX_HOLE_LENGTH
        ) { onAction(CustomizeAction.ChangeHoleLength(it)) }

        bindSeekBar(seekHoleCorner, config.holeCorner,
            EdgeLightingConfig.MIN_HOLE_CORNER, EdgeLightingConfig.MAX_HOLE_CORNER
        ) { onAction(CustomizeAction.ChangeHoleCorner(it)) }
    }

    private fun bindInfinitySliders(config: EdgeLightingConfig) {
        val isU = config.infinityShape == EdgeLightingConfig.INFINITY_SHAPE_U
        setRadioIcon(rbInfinityU, isU)
        setRadioIcon(rbInfinityV, !isU)

        optionInfinityU.setOnClickListener {
            onAction(CustomizeAction.SelectInfinityShape(EdgeLightingConfig.INFINITY_SHAPE_U))
        }
        optionInfinityV.setOnClickListener {
            onAction(CustomizeAction.SelectInfinityShape(EdgeLightingConfig.INFINITY_SHAPE_V))
        }

        bindSeekBar(seekInfinityWidth, config.infinityWidth,
            EdgeLightingConfig.MIN_INFINITY_WIDTH, EdgeLightingConfig.MAX_INFINITY_WIDTH
        ) { onAction(CustomizeAction.ChangeInfinityWidth(it)) }

        bindSeekBar(seekInfinityHeight, config.infinityHeight,
            EdgeLightingConfig.MIN_INFINITY_HEIGHT, EdgeLightingConfig.MAX_INFINITY_HEIGHT
        ) { onAction(CustomizeAction.ChangeInfinityHeight(it)) }

        bindSeekBar(seekInfinityRadiusTop, config.infinityRadiusTop,
            EdgeLightingConfig.MIN_INFINITY_RADIUS_TOP, EdgeLightingConfig.MAX_INFINITY_RADIUS_TOP
        ) { onAction(CustomizeAction.ChangeInfinityRadiusTop(it)) }

        bindSeekBar(seekInfinityRadiusBottom, config.infinityRadiusBottom,
            EdgeLightingConfig.MIN_INFINITY_RADIUS_BOTTOM, EdgeLightingConfig.MAX_INFINITY_RADIUS_BOTTOM
        ) { onAction(CustomizeAction.ChangeInfinityRadiusBottom(it)) }
    }

    private fun bindSeekBar(
        seekBar: SeekBar,
        value: Float,
        min: Float,
        max: Float,
        onChange: (Float) -> Unit
    ) {
        seekBar.setOnSeekBarChangeListener(null)
        seekBar.progress = ((value - min) / (max - min) * 100).toInt().coerceIn(0, 100)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val mapped = min + (progress / 100f) * (max - min)
                    onChange(mapped)
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun setRadioIcon(view: ImageView, isSelected: Boolean) {
        view.setImageResource(
            if (isSelected) {
                R.drawable.radio_true
            } else {
                R.drawable.radio_false
            }
        )
    }

    private fun getNotchTypeIconRes(type: NotchType, isSelected: Boolean): Int {
        return if (isSelected) {
            NOTCH_TYPE_ICONS_SELECTED[type] ?: (NOTCH_TYPE_ICONS[type] ?: R.drawable.icon_enable_full)
        } else {
            NOTCH_TYPE_ICONS[type] ?: R.drawable.icon_enable_full
        }
    }
}
