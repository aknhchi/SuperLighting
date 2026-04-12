package com.example.superlighting.ui.customize.adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.model.NotchType
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.CustomizeUiState
import com.example.superlighting.ui.customize.section.BorderStyleSectionDelegate
import com.example.superlighting.ui.customize.section.NotchSectionDelegate
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.material.switchmaterial.SwitchMaterial

/**
 * Sealed class đại diện cho các section trên màn Customize.
 * Mỗi section tương ứng một viewType trong RecyclerView.
 */
sealed class CustomizeSection {
    data object BorderColor : CustomizeSection()
    data object AnimationSlider : CustomizeSection()
    data object AnimationType : CustomizeSection()
    data object BorderStyle : CustomizeSection()
    data object Notch : CustomizeSection()
    data object Background : CustomizeSection()
}

/**
 * Adapter cho RecyclerView chính của màn Customize.
 * 6 viewType tương ứng 6 section theo Figma design.
 * Không chứa business logic — chỉ bind data và emit action qua callback.
 */
class CustomizeSectionAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val sections = listOf(
        CustomizeSection.BorderColor,
        CustomizeSection.AnimationSlider,
        CustomizeSection.AnimationType,
        CustomizeSection.BorderStyle,
        CustomizeSection.Notch,
        CustomizeSection.Background
    )

    private var state = CustomizeUiState()
    private var hasReceivedState = false
    private val horizontalViewPool = RecyclerView.RecycledViewPool()

    fun updateState(newState: CustomizeUiState) {
        val oldState = state
        state = newState

        // Smart diff: chỉ rebind section thực sự thay đổi
        if (!hasReceivedState) {
            hasReceivedState = true
            // Lần đầu → bind tất cả
            notifyDataSetChanged()
            return
        }

        val oldConfig = oldState.config
        val newConfig = newState.config

        // Section 0: BorderColor — thay đổi khi preset hoặc colorMode đổi
        if (oldConfig.colorPresetIndex != newConfig.colorPresetIndex ||
            oldState.colorMode != newState.colorMode ||
            oldState.presets !== newState.presets) {
            notifyItemChanged(0)
        }

        // Section 1: AnimSlider — borderWidth, inner/outer radius, animDuration
        if (oldConfig.borderWidth != newConfig.borderWidth ||
            oldConfig.edgeInset != newConfig.edgeInset ||
            oldConfig.innerCornerRadius != newConfig.innerCornerRadius ||
            oldConfig.outerCornerRadius != newConfig.outerCornerRadius ||
            oldConfig.animationDuration != newConfig.animationDuration) {
            notifyItemChanged(1, "SLIDER")
        }

        // Section 2: AnimType — animDirection
        if (oldConfig.animDirection != newConfig.animDirection) {
            notifyItemChanged(2)
        }

        // Section 3: BorderStyle — category, items, borderStyleId, drawableResId
        if (oldState.selectedBorderStyleCategory != newState.selectedBorderStyleCategory ||
            oldState.borderStyleItems !== newState.borderStyleItems ||
            oldConfig.borderStyleId != newConfig.borderStyleId ||
            oldConfig.borderStyleDrawableResId != newConfig.borderStyleDrawableResId ||
            oldConfig.borderStyleCategory != newConfig.borderStyleCategory) {
            notifyItemChanged(3)
        }

        // Section 4: Notch — notch params
        if (oldConfig.notchEnabled != newConfig.notchEnabled ||
            oldConfig.notchType != newConfig.notchType ||
            oldConfig.notchWidthTop != newConfig.notchWidthTop ||
            oldConfig.notchWidthBottom != newConfig.notchWidthBottom ||
            oldConfig.notchHeight != newConfig.notchHeight ||
            oldConfig.notchRadiusTop != newConfig.notchRadiusTop ||
            oldConfig.notchRadiusBottom != newConfig.notchRadiusBottom ||
            oldConfig.holeShape != newConfig.holeShape ||
            oldConfig.holePosH != newConfig.holePosH ||
            oldConfig.holePosV != newConfig.holePosV ||
            oldConfig.holeRadius != newConfig.holeRadius ||
            oldConfig.holeWidth != newConfig.holeWidth ||
            oldConfig.holeLength != newConfig.holeLength ||
            oldConfig.holeCorner != newConfig.holeCorner) {
            notifyItemChanged(4)
        }

        // Section 5: Background
        if (oldConfig.backgroundId != newConfig.backgroundId ||
            oldConfig.backgroundUri != newConfig.backgroundUri ||
            oldState.backgroundItems !== newState.backgroundItems ||
            oldState.isBackgroundLoading != newState.isBackgroundLoading) {
            notifyItemChanged(5)
        }
    }

    override fun getItemCount(): Int = sections.size

    override fun getItemViewType(position: Int): Int = position

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> BorderColorVH(inflater.inflate(R.layout.item_section_border_color, parent, false))
            1 -> AnimSliderVH(inflater.inflate(R.layout.item_section_animation_slider, parent, false))
            2 -> AnimTypeVH(inflater.inflate(R.layout.item_section_animation_type, parent, false))
            3 -> BorderStyleVH(inflater.inflate(R.layout.item_section_border_style, parent, false), onAction, horizontalViewPool)
            4 -> NotchVH(inflater.inflate(R.layout.item_section_notch, parent, false))
            5 -> BackgroundVH(inflater.inflate(R.layout.item_section_background, parent, false))
            else -> throw IllegalArgumentException("Unknown viewType: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.contains("SLIDER")) {
            if (holder is AnimSliderVH) {
                holder.bindVisualState(state.config)
            }
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is BorderColorVH -> holder.bind(state, onAction)
            is AnimSliderVH -> holder.bind(state.config, onAction)
            is AnimTypeVH -> holder.bind(state.config, onAction)
            is BorderStyleVH -> holder.bind(state)
            is NotchVH -> holder.bind(state.config, onAction)
            is BackgroundVH -> holder.bind(state, onAction)
        }
    }

    // ============================================================
    // ViewHolders
    // ============================================================

    class BorderColorVH(view: View) : RecyclerView.ViewHolder(view) {
        private val rbOneColor: RadioButton = view.findViewById(R.id.rbOneColor)
        private val rbTwoColor: RadioButton = view.findViewById(R.id.rbTwoColor)
        private val rbThreeColor: RadioButton = view.findViewById(R.id.rbThreeColor)
        private val rbFourColor: RadioButton = view.findViewById(R.id.rbFourColor)
        private val rbCustomColor: RadioButton = view.findViewById(R.id.rbCustomColor)
        private val rvPresets: RecyclerView = view.findViewById(R.id.rvColorPresets)
        private var presetAdapter: ColorPresetAdapter? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            rbOneColor.isChecked = state.colorMode == ColorMode.ONE_COLOR
            rbTwoColor.isChecked = state.colorMode == ColorMode.TWO_COLOR
            rbThreeColor.isChecked = state.colorMode == ColorMode.THREE_COLOR
            rbFourColor.isChecked = state.colorMode == ColorMode.FOUR_COLOR
            rbCustomColor.isChecked = state.colorMode == ColorMode.CUSTOM

            rbOneColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.ONE_COLOR)) }
            rbTwoColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.TWO_COLOR)) }
            rbThreeColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.THREE_COLOR)) }
            rbFourColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.FOUR_COLOR)) }
            rbCustomColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.CUSTOM)) }

            // Color presets grid
            if (presetAdapter == null) {
                presetAdapter = ColorPresetAdapter(onAction)
                rvPresets.layoutManager = GridLayoutManager(rvPresets.context, 6)
                rvPresets.adapter = presetAdapter
                rvPresets.setHasFixedSize(true)
                rvPresets.itemAnimator = null
            }
            presetAdapter?.update(state.presets, state.config.colorPresetIndex)
        }
    }

    class AnimSliderVH(view: View) : RecyclerView.ViewHolder(view) {
        private val seekSpeed: SeekBar = view.findViewById(R.id.seekAnimSpeed)
        private val seekBorder: SeekBar = view.findViewById(R.id.seekBorderSize)
        private val seekEdgeInset: SeekBar = view.findViewById(R.id.seekEdgeInset)
        private val seekInnerRadius: SeekBar = view.findViewById(R.id.seekInnerRadius)
        private val seekOuterRadius: SeekBar = view.findViewById(R.id.seekOuterRadius)
        private val tvSpeedValue: TextView = view.findViewById(R.id.tvAnimSpeedValue)
        private val tvBorderValue: TextView = view.findViewById(R.id.tvBorderSizeValue)
        private val tvEdgeInsetValue: TextView = view.findViewById(R.id.tvEdgeInsetValue)
        private val tvInnerRadiusValue: TextView = view.findViewById(R.id.tvInnerRadiusValue)
        private val tvOuterRadiusValue: TextView = view.findViewById(R.id.tvOuterRadiusValue)

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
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

    class AnimTypeVH(view: View) : RecyclerView.ViewHolder(view) {
        private val rvAnimTypes: RecyclerView = view.findViewById(R.id.rvAnimTypes)
        private var animAdapter: AnimDirectionAdapter? = null

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            if (animAdapter == null) {
                animAdapter = AnimDirectionAdapter(onAction)
                rvAnimTypes.layoutManager = GridLayoutManager(rvAnimTypes.context, 4)
                rvAnimTypes.adapter = animAdapter
                rvAnimTypes.setHasFixedSize(true)
                rvAnimTypes.itemAnimator = null
            }
            animAdapter?.update(config.animDirection)
        }
    }

    class BorderStyleVH(
        view: View,
        onAction: (CustomizeAction) -> Unit,
        viewPool: RecyclerView.RecycledViewPool
    ) : RecyclerView.ViewHolder(view) {
        private val layoutTabs: LinearLayout = view.findViewById(R.id.layoutTabs)
        private val rvStyles: RecyclerView = view.findViewById(R.id.rvBorderStyles)
        private val delegate = BorderStyleSectionDelegate(onAction, viewPool)

        fun bind(state: CustomizeUiState) {
            delegate.bind(layoutTabs, rvStyles, state)
        }
    }

    class NotchVH(view: View) : RecyclerView.ViewHolder(view) {
        private val switchNotch: SwitchMaterial = view.findViewById(R.id.switchNotch)
        private var delegate: NotchSectionDelegate? = null

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            switchNotch.setOnCheckedChangeListener(null)
            switchNotch.isChecked = config.notchEnabled
            switchNotch.setOnCheckedChangeListener { _, checked ->
                onAction(CustomizeAction.ToggleNotch(checked))
            }

            if (delegate == null) delegate = NotchSectionDelegate(itemView, onAction)
            delegate?.bind(config)
        }
    }

    class BackgroundVH(view: View) : RecyclerView.ViewHolder(view) {
        private val rvBgs: RecyclerView = view.findViewById(R.id.rvBackgrounds)
        private val switchBackground: SwitchMaterial = view.findViewById(R.id.switchBackground)
        private val shimmerBackgrounds: ShimmerFrameLayout = view.findViewById(R.id.shimmerBackgrounds)
        private var bgAdapter: BackgroundPreviewAdapter? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            if (bgAdapter == null) {
                bgAdapter = BackgroundPreviewAdapter(onAction)
                rvBgs.layoutManager = LinearLayoutManager(rvBgs.context, LinearLayoutManager.HORIZONTAL, false)
                rvBgs.adapter = bgAdapter
                rvBgs.setHasFixedSize(true)
                rvBgs.itemAnimator = null
            }

            switchBackground.setOnCheckedChangeListener(null)
            switchBackground.isChecked = state.config.hasBackground
            switchBackground.isEnabled = state.backgroundItems.size > 1
            switchBackground.setOnCheckedChangeListener { _, checked ->
                onAction(CustomizeAction.ToggleBackgroundEnabled(checked))
            }

            if (state.isBackgroundLoading) {
                rvBgs.visibility = View.GONE
                shimmerBackgrounds.visibility = View.VISIBLE
                shimmerBackgrounds.startShimmer()
                return
            }

            shimmerBackgrounds.stopShimmer()
            shimmerBackgrounds.visibility = View.GONE
            rvBgs.visibility = View.VISIBLE
            bgAdapter?.submitItems(
                items = state.backgroundItems,
                selectedBackgroundId = state.config.backgroundId,
                selectedBackgroundUri = state.config.backgroundUri
            )
        }
    }

    // ============================================================
    // Inner sub-adapters for child RecyclerViews
    // ============================================================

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

        override fun getItemCount() = presets.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_color_preset, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val preset = presets[position]
            val container = holder.itemContainer
            val isSelected = preset.id == selectedPresetId

            container.setBackgroundResource(
                if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
            )

            // Build color dots
            val layoutColors = holder.layoutColors
            layoutColors.removeAllViews()
            val dotSize = (16 * container.context.resources.displayMetrics.density).toInt()
            val colsPerRow = 2
            preset.colors.take(4).forEachIndexed { _, color ->
                val dot = View(container.context).apply {
                    val gd = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(color)
                    }
                    background = gd
                    layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                        marginEnd = 2
                        bottomMargin = 2
                    }
                }
                layoutColors.addView(dot)
            }

            holder.itemRoot.setOnClickListener {
                onAction(CustomizeAction.SelectColorPreset(preset.id))
            }
        }

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val itemRoot: View = view.findViewById(R.id.itemRoot)
            val itemContainer: FrameLayout = view.findViewById(R.id.itemContainer)
            val layoutColors: LinearLayout = view.findViewById(R.id.layoutColors)
        }
    }

    class AnimDirectionAdapter(
        private val onAction: (CustomizeAction) -> Unit
    ) : RecyclerView.Adapter<AnimDirectionAdapter.VH>() {
        private val directions = AnimDirection.entries.toList()
        private var selected: AnimDirection = AnimDirection.CLOCKWISE

        fun update(selectedDir: AnimDirection) {
            selected = selectedDir
            notifyDataSetChanged()
        }

        override fun getItemCount() = directions.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_anim_direction, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val dir = directions[position]
            val isSelected = dir == selected
            val ctx = holder.itemView.context

            holder.tvLabel.text = when (dir) {
                AnimDirection.CLOCKWISE -> ctx.getString(R.string.clockwise)
                AnimDirection.COUNTER_CLOCKWISE -> ctx.getString(R.string.anti_clockwise)
                AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> ctx.getString(R.string.tr_to_bl)
                AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> ctx.getString(R.string.bl_to_tr)
                AnimDirection.BOTTOM_TO_TOP -> ctx.getString(R.string.bottom_to_top)
                AnimDirection.TOP_TO_BOTTOM -> ctx.getString(R.string.top_to_bottom)
                AnimDirection.FLICKER -> ctx.getString(R.string.flicker)
                AnimDirection.SNAKE -> ctx.getString(R.string.snake)
            }
            bindDirectionIcon(holder.ivDirectionIcon, dir)

            holder.itemRoot.setBackgroundResource(
                if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
            )

            holder.itemRoot.setOnClickListener {
                onAction(CustomizeAction.SelectAnimDirection(dir))
            }
        }

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val itemRoot: View = view.findViewById(R.id.itemRoot)
            val ivDirectionIcon: ImageView = view.findViewById(R.id.ivDirectionIcon)
            val tvLabel: TextView = view.findViewById(R.id.tvLabel)
        }

        private fun bindDirectionIcon(iconView: ImageView, direction: AnimDirection) {
            val iconRes = when (direction) {
                AnimDirection.CLOCKWISE -> R.drawable.ic_clock
                AnimDirection.COUNTER_CLOCKWISE -> R.drawable.ic_anti_clock
                AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> R.drawable.ic_bottom_left
                AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> R.drawable.ic_top_right
                AnimDirection.BOTTOM_TO_TOP -> R.drawable.ic_to_top
                AnimDirection.TOP_TO_BOTTOM -> R.drawable.ic_top_to
                AnimDirection.FLICKER -> R.drawable.ic_flicker
                AnimDirection.SNAKE -> R.drawable.ic_snacke
            }
            iconView.setImageResource(iconRes)
            iconView.scaleX = 1f
            iconView.scaleY = 1f
        }
    }

    // BorderStyleGridAdapter đã được tách sang section/BorderStyleSectionDelegate.kt

}

