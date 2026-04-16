package com.example.superlighting.ui.customize.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.CustomizeUiState
import com.example.superlighting.ui.customize.section.AnimSliderSectionDelegate
import com.example.superlighting.ui.customize.section.AnimationTypeSectionDelegate
import com.example.superlighting.ui.customize.section.BackgroundSectionDelegate
import com.example.superlighting.ui.customize.section.BorderColorSectionDelegate
import com.example.superlighting.ui.customize.section.BorderStyleSectionDelegate
import com.example.superlighting.ui.customize.section.CustomizeToggleUi
import com.example.superlighting.ui.customize.section.NotchSectionDelegate

sealed class CustomizeSection {
    data object BorderColor : CustomizeSection()
    data object AnimationSlider : CustomizeSection()
    data object AnimationType : CustomizeSection()
    data object BorderStyle : CustomizeSection()
    data object Notch : CustomizeSection()
    data object Background : CustomizeSection()
}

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

        if (!hasReceivedState) {
            hasReceivedState = true
            notifyDataSetChanged()
            return
        }

        CustomizeSectionChangeDetector
            .detect(oldState, newState)
            .forEach { update ->
                if (update.payload == null) {
                    notifyItemChanged(update.position)
                } else {
                    notifyItemChanged(update.position, update.payload)
                }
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
            3 -> BorderStyleVH(
                inflater.inflate(R.layout.item_section_border_style, parent, false),
                onAction,
                horizontalViewPool
            )
            4 -> NotchVH(inflater.inflate(R.layout.item_section_notch, parent, false))
            5 -> BackgroundVH(inflater.inflate(R.layout.item_section_background, parent, false))
            else -> throw IllegalArgumentException("Unknown viewType: $viewType")
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isNotEmpty() && payloads.contains(CustomizeSectionChangeDetector.PAYLOAD_SLIDER)) {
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

    class BorderColorVH(view: View) : RecyclerView.ViewHolder(view) {
        private var delegate: BorderColorSectionDelegate? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            if (delegate == null) delegate = BorderColorSectionDelegate(itemView, onAction)
            delegate?.bind(state)
        }
    }

    class AnimSliderVH(view: View) : RecyclerView.ViewHolder(view) {
        private var delegate: AnimSliderSectionDelegate? = null

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            if (delegate == null) delegate = AnimSliderSectionDelegate(itemView, onAction)
            delegate?.bind(config)
        }

        fun bindVisualState(config: EdgeLightingConfig) {
            delegate?.bindVisualState(config)
        }
    }

    class AnimTypeVH(view: View) : RecyclerView.ViewHolder(view) {
        private var delegate: AnimationTypeSectionDelegate? = null

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            if (delegate == null) delegate = AnimationTypeSectionDelegate(itemView, onAction)
            delegate?.bind(config)
        }
    }

    class BorderStyleVH(
        view: View,
        onAction: (CustomizeAction) -> Unit,
        viewPool: RecyclerView.RecycledViewPool
    ) : RecyclerView.ViewHolder(view) {

        private val switchBorderStyle: ImageView = view.findViewById(R.id.switchBorderStyle)
        private val layoutTabs: RecyclerView = view.findViewById(R.id.layoutTabs)
        private val rvStyles: RecyclerView = view.findViewById(R.id.rvBorderStyles)

        private val delegate = BorderStyleSectionDelegate(onAction, viewPool)
        private val actionHandler = onAction

        fun bind(state: CustomizeUiState) {
            delegate.bind(layoutTabs, rvStyles, state)

            val isEnabled = state.config.borderStyleId > 0 && state.config.borderStyleDrawableResId != 0
            CustomizeToggleUi.setToggleIcon(switchBorderStyle, isEnabled)
            switchBorderStyle.setOnClickListener {
                actionHandler(CustomizeAction.ToggleBorderStyle(!isEnabled))
            }
        }
    }

    class NotchVH(view: View) : RecyclerView.ViewHolder(view) {
        private var delegate: NotchSectionDelegate? = null

        fun bind(config: EdgeLightingConfig, onAction: (CustomizeAction) -> Unit) {
            if (delegate == null) delegate = NotchSectionDelegate(itemView, onAction)
            delegate?.bind(config)
        }
    }

    class BackgroundVH(view: View) : RecyclerView.ViewHolder(view) {
        private var delegate: BackgroundSectionDelegate? = null

        fun bind(state: CustomizeUiState, onAction: (CustomizeAction) -> Unit) {
            if (delegate == null) delegate = BackgroundSectionDelegate(itemView, onAction)
            delegate?.bind(state)
        }
    }
}
