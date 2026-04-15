package com.example.superlighting.ui.customize.section

import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.adapter.AnimDirectionAdapter

class AnimationTypeSectionDelegate(
    private val itemView: View,
    private val onAction: (CustomizeAction) -> Unit
) {

    private val rvAnimTypes: RecyclerView = itemView.findViewById(R.id.rvAnimTypes)
    private var animAdapter: AnimDirectionAdapter? = null

    fun bind(config: EdgeLightingConfig) {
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
