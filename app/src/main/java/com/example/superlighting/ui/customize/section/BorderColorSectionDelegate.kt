package com.example.superlighting.ui.customize.section

import android.view.View
import android.widget.ImageView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.CustomizeUiState
import com.example.superlighting.ui.customize.adapter.ColorPresetAdapter

class BorderColorSectionDelegate(
    private val itemView: View,
    private val onAction: (CustomizeAction) -> Unit
) {

    private val optionOneColor: View = itemView.findViewById(R.id.optionOneColor)
    private val optionTwoColor: View = itemView.findViewById(R.id.optionTwoColor)
    private val optionThreeColor: View = itemView.findViewById(R.id.optionThreeColor)
    private val optionFourColor: View = itemView.findViewById(R.id.optionFourColor)
    private val optionCustomColor: View = itemView.findViewById(R.id.optionCustomColor)

    private val rbOneColor: ImageView = itemView.findViewById(R.id.rbOneColor)
    private val rbTwoColor: ImageView = itemView.findViewById(R.id.rbTwoColor)
    private val rbThreeColor: ImageView = itemView.findViewById(R.id.rbThreeColor)
    private val rbFourColor: ImageView = itemView.findViewById(R.id.rbFourColor)
    private val rbCustomColor: ImageView = itemView.findViewById(R.id.rbCustomColor)

    private val rvPresets: RecyclerView = itemView.findViewById(R.id.rvColorPresets)
    private var presetAdapter: ColorPresetAdapter? = null

    fun bind(state: CustomizeUiState) {
        bindColorMode(state.colorMode)
        bindPresets(state)
    }

    private fun bindColorMode(colorMode: ColorMode) {
        setRadioIcon(rbOneColor, colorMode == ColorMode.ONE_COLOR)
        setRadioIcon(rbTwoColor, colorMode == ColorMode.TWO_COLOR)
        setRadioIcon(rbThreeColor, colorMode == ColorMode.THREE_COLOR)
        setRadioIcon(rbFourColor, colorMode == ColorMode.FOUR_COLOR)
        setRadioIcon(rbCustomColor, colorMode == ColorMode.CUSTOM)

        optionOneColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.ONE_COLOR)) }
        optionTwoColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.TWO_COLOR)) }
        optionThreeColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.THREE_COLOR)) }
        optionFourColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.FOUR_COLOR)) }
        optionCustomColor.setOnClickListener { onAction(CustomizeAction.SelectColorMode(ColorMode.CUSTOM)) }
    }

    private fun bindPresets(state: CustomizeUiState) {
        if (presetAdapter == null) {
            presetAdapter = ColorPresetAdapter(onAction)
            rvPresets.layoutManager = GridLayoutManager(rvPresets.context, 6)
            rvPresets.adapter = presetAdapter
            rvPresets.setHasFixedSize(true)
            rvPresets.itemAnimator = null
        }
        presetAdapter?.update(state.presets, state.config.colorPresetIndex)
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
}
