package com.example.superlighting.ui.customize.adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioGroup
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

    fun updateState(newState: CustomizeUiState) {
        state = newState
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = sections.size

    override fun getItemViewType(position: Int): Int = position

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> BorderColorVH(inflater.inflate(R.layout.item_section_border_color, parent, false))
            1 -> AnimSliderVH(inflater.inflate(R.layout.item_section_animation_slider, parent, false))
            2 -> AnimTypeVH(inflater.inflate(R.layout.item_section_animation_type, parent, false))
            3 -> BorderStyleVH(inflater.inflate(R.layout.item_section_border_style, parent, false))
            4 -> NotchVH(inflater.inflate(R.layout.item_section_notch, parent, false))
            5 -> BackgroundVH(inflater.inflate(R.layout.item_section_background, parent, false))
            else -> throw IllegalArgumentException("Unknown viewType: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is BorderColorVH -> holder.bind(state, onAction)
            is AnimSliderVH -> holder.bind(state.config, onAction)
            is AnimTypeVH -> holder.bind(state.config, onAction)
            is BorderStyleVH -> holder.bind(state, onAction)
            is NotchVH -> holder.bind(state.config, onAction)
            is BackgroundVH -> holder.bind(state, onAction)
        }
    }

    // ============================================================
    // ViewHolders
    // ============================================================

    class BorderColorVH(view: View) : RecyclerView.ViewHolder(view) {
        private val rgColorMode: RadioGroup = view.findViewById(R.id.rgColorMode)
        private val rvPresets: RecyclerView = view.findViewById(R.id.rvColorPresets)
        private var presetAdapter: ColorPresetAdapter? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            // Color mode radio
            val radioId = when (state.colorMode) {
                ColorMode.ONE_COLOR -> R.id.rbOneColor
                ColorMode.TWO_COLOR -> R.id.rbTwoColor
                ColorMode.THREE_COLOR -> R.id.rbThreeColor
                ColorMode.FOUR_COLOR -> R.id.rbFourColor
                ColorMode.CUSTOM -> R.id.rbCustomColor
            }
            rgColorMode.setOnCheckedChangeListener(null)
            rgColorMode.check(radioId)
            rgColorMode.setOnCheckedChangeListener { _, checkedId ->
                val mode = when (checkedId) {
                    R.id.rbOneColor -> ColorMode.ONE_COLOR
                    R.id.rbTwoColor -> ColorMode.TWO_COLOR
                    R.id.rbThreeColor -> ColorMode.THREE_COLOR
                    R.id.rbFourColor -> ColorMode.FOUR_COLOR
                    R.id.rbCustomColor -> ColorMode.CUSTOM
                    else -> return@setOnCheckedChangeListener
                }
                onAction(CustomizeAction.SelectColorMode(mode))
            }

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
        private val seekRadBot: SeekBar = view.findViewById(R.id.seekRadiusBottom)
        private val seekRadTop: SeekBar = view.findViewById(R.id.seekRadiusTop)
        private val tvSpeedValue: TextView = view.findViewById(R.id.tvAnimSpeedValue)
        private val tvBorderValue: TextView = view.findViewById(R.id.tvBorderSizeValue)
        private val tvRadiusBottomValue: TextView = view.findViewById(R.id.tvRadiusBottomValue)
        private val tvRadiusTopValue: TextView = view.findViewById(R.id.tvRadiusTopValue)

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            // Map config values to 0-100 slider progress
            seekSpeed.progress = mapToProgress(
                config.animationDuration.toFloat(),
                EdgeLightingConfig.MIN_ANIMATION_DURATION.toFloat(),
                EdgeLightingConfig.MAX_ANIMATION_DURATION.toFloat()
            )
            seekBorder.progress = mapToProgress(
                config.borderWidth,
                EdgeLightingConfig.MIN_BORDER_WIDTH,
                EdgeLightingConfig.MAX_BORDER_WIDTH
            )
            seekRadBot.progress = mapToProgress(
                config.cornerRadiusBottom,
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
            seekRadTop.progress = mapToProgress(
                config.cornerRadius,
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )

            tvSpeedValue.text = formatDuration(config.animationDuration)
            tvBorderValue.text = formatDp(config.borderWidth)
            tvRadiusBottomValue.text = formatDp(config.cornerRadiusBottom)
            tvRadiusTopValue.text = formatDp(config.cornerRadius)

            seekSpeed.setOnSeekListener { progress ->
                val value = mapFromProgress(
                    progress,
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
            seekRadBot.setOnSeekListener { progress ->
                val value = mapFromProgress(
                    progress,
                    EdgeLightingConfig.MIN_CORNER_RADIUS,
                    EdgeLightingConfig.MAX_CORNER_RADIUS
                )
                tvRadiusBottomValue.text = formatDp(value)
                onAction(CustomizeAction.ChangeRadiusBottom(value))
            }
            seekRadTop.setOnSeekListener { progress ->
                val value = mapFromProgress(
                    progress,
                    EdgeLightingConfig.MIN_CORNER_RADIUS,
                    EdgeLightingConfig.MAX_CORNER_RADIUS
                )
                tvRadiusTopValue.text = formatDp(value)
                onAction(CustomizeAction.ChangeRadiusTop(value))
            }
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

    class BorderStyleVH(view: View) : RecyclerView.ViewHolder(view) {
        private val layoutTabs: LinearLayout = view.findViewById(R.id.layoutTabs)
        private val rvStyles: RecyclerView = view.findViewById(R.id.rvBorderStyles)
        private var styleAdapter: BorderStyleGridAdapter? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            // Build tabs
            if (layoutTabs.childCount == 0) {
                state.borderStyleCategories.forEach { cat ->
                    val tv = TextView(layoutTabs.context).apply {
                        text = cat
                        textSize = 10f
                        setPadding(24, 6, 24, 6)
                        setOnClickListener {
                            onAction(CustomizeAction.SelectBorderStyleCategory(cat))
                        }
                    }
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = 12 }
                    layoutTabs.addView(tv, params)
                }
            }
            // Update tab appearance
            layoutTabs.children.forEachIndexed { i, child ->
                val tv = child as? TextView ?: return@forEachIndexed
                val isActive = state.borderStyleCategories.getOrNull(i) == state.selectedBorderStyleCategory
                tv.setBackgroundResource(if (isActive) R.drawable.bg_tab_active else R.drawable.bg_tab_inactive)
                tv.setTextColor(
                    ContextCompat.getColor(
                        tv.context,
                        if (isActive) R.color.neutral_900 else R.color.neutral_200
                    )
                )
            }

            // Style grid
            if (styleAdapter == null) {
                styleAdapter = BorderStyleGridAdapter(onAction)
                rvStyles.layoutManager = GridLayoutManager(rvStyles.context, 6)
                rvStyles.adapter = styleAdapter
                rvStyles.setHasFixedSize(true)
                rvStyles.itemAnimator = null
            }
            styleAdapter?.update(state.borderStyleItems, state.config.borderStyleId)
        }
    }

    class NotchVH(view: View) : RecyclerView.ViewHolder(view) {
        private val switchNotch: SwitchMaterial = view.findViewById(R.id.switchNotch)
        private val layoutTypes: LinearLayout = view.findViewById(R.id.layoutNotchTypes)
        private val seekWidthTop: SeekBar = view.findViewById(R.id.seekNotchWidthTop)
        private val seekWidthBottom: SeekBar = view.findViewById(R.id.seekNotchWidthBottom)
        private val seekHeight: SeekBar = view.findViewById(R.id.seekNotchHeight)
        private val seekRadTop: SeekBar = view.findViewById(R.id.seekNotchRadiusTop)
        private val seekRadBottom: SeekBar = view.findViewById(R.id.seekNotchRadiusBottom)

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            switchNotch.setOnCheckedChangeListener(null)
            switchNotch.isChecked = config.notchEnabled
            switchNotch.setOnCheckedChangeListener { _, checked ->
                onAction(CustomizeAction.ToggleNotch(checked))
            }

            // Build notch type cards
            if (layoutTypes.childCount == 0) {
                NotchType.entries.forEach { type ->
                    val card = buildNotchTypeCard(layoutTypes, type, onAction)
                    layoutTypes.addView(card)
                }
            }
            // Update selection
            layoutTypes.children.forEachIndexed { i, child ->
                val type = NotchType.entries.getOrNull(i) ?: return@forEachIndexed
                val isSelected = type.key == config.notchType
                child.setBackgroundResource(
                    if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
                )
            }

            // Sliders
            bindNotchSeekBar(seekWidthTop, config.notchWidthTop,
                EdgeLightingConfig.MIN_NOTCH_WIDTH, EdgeLightingConfig.MAX_NOTCH_WIDTH) {
                onAction(CustomizeAction.ChangeNotchWidthTop(it))
            }
            bindNotchSeekBar(seekWidthBottom, config.notchWidthBottom,
                EdgeLightingConfig.MIN_NOTCH_WIDTH, EdgeLightingConfig.MAX_NOTCH_WIDTH) {
                onAction(CustomizeAction.ChangeNotchWidthBottom(it))
            }
            bindNotchSeekBar(seekHeight, config.notchHeight,
                EdgeLightingConfig.MIN_NOTCH_HEIGHT, EdgeLightingConfig.MAX_NOTCH_HEIGHT) {
                onAction(CustomizeAction.ChangeNotchHeight(it))
            }
            bindNotchSeekBar(seekRadTop, config.notchRadiusTop,
                EdgeLightingConfig.MIN_NOTCH_RADIUS, EdgeLightingConfig.MAX_NOTCH_RADIUS) {
                onAction(CustomizeAction.ChangeNotchRadiusTop(it))
            }
            bindNotchSeekBar(seekRadBottom, config.notchRadiusBottom,
                EdgeLightingConfig.MIN_NOTCH_RADIUS, EdgeLightingConfig.MAX_NOTCH_RADIUS) {
                onAction(CustomizeAction.ChangeNotchRadiusBottom(it))
            }
        }

        private fun buildNotchTypeCard(
            parent: LinearLayout,
            type: NotchType,
            onAction: (CustomizeAction) -> Unit
        ): View {
            val ctx = parent.context
            val layout = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                setPadding(12, 12, 12, 12)
                background = ContextCompat.getDrawable(ctx, R.drawable.bg_item_default)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = 8
                }
                setOnClickListener { onAction(CustomizeAction.SelectNotchType(type)) }
            }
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
            }
            layout.addView(label)
            return layout
        }

        private fun bindNotchSeekBar(
            seekBar: SeekBar,
            value: Float,
            min: Float,
            max: Float,
            onChange: (Float) -> Unit
        ) {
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
        private var selectedIndex: Int = 0

        fun update(presets: List<EdgePreset>, selected: Int) {
            this.presets = presets
            this.selectedIndex = selected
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
            val isSelected = position == selectedIndex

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
                onAction(CustomizeAction.SelectColorPreset(position))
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
            holder.tvShortCode.text = when (dir) {
                AnimDirection.CLOCKWISE -> "CW"
                AnimDirection.COUNTER_CLOCKWISE -> "CCW"
                AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> "TR"
                AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> "BL"
                AnimDirection.BOTTOM_TO_TOP -> "BT"
                AnimDirection.TOP_TO_BOTTOM -> "TB"
                AnimDirection.FLICKER -> "FX"
                AnimDirection.SNAKE -> "SN"
            }

            holder.itemRoot.setBackgroundResource(
                if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
            )

            holder.itemRoot.setOnClickListener {
                onAction(CustomizeAction.SelectAnimDirection(dir))
            }
        }

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val itemRoot: View = view.findViewById(R.id.itemRoot)
            val tvShortCode: TextView = view.findViewById(R.id.tvShortCode)
            val tvLabel: TextView = view.findViewById(R.id.tvLabel)
        }
    }

    class BorderStyleGridAdapter(
        private val onAction: (CustomizeAction) -> Unit
    ) : RecyclerView.Adapter<BorderStyleGridAdapter.VH>() {
        private var items: List<BorderStyleItem> = emptyList()
        private var selectedId: Int = 0

        fun update(items: List<BorderStyleItem>, selected: Int) {
            this.items = items
            this.selectedId = selected
            notifyDataSetChanged()
        }

        override fun getItemCount() = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_border_style, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val isSelected = item.id == selectedId

            holder.ivIcon.setImageResource(item.iconResId)
            holder.itemRoot.setBackgroundResource(
                if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
            )
            holder.itemRoot.setOnClickListener {
                onAction(CustomizeAction.SelectBorderStyle(item.id))
            }
        }

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val itemRoot: View = view.findViewById(R.id.itemRoot)
            val ivIcon: android.widget.ImageView = view.findViewById(R.id.ivStyleIcon)
        }
    }

}
