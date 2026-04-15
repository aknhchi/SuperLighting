package com.example.superlighting.ui.customize.section

import android.view.View
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.CustomizeUiState
import com.example.superlighting.ui.customize.adapter.BackgroundPreviewAdapter
import com.facebook.shimmer.ShimmerFrameLayout

class BackgroundSectionDelegate(
    private val itemView: View,
    private val onAction: (CustomizeAction) -> Unit
) {

    private val rvBackgrounds: RecyclerView = itemView.findViewById(R.id.rvBackgrounds)
    private val switchBackground: ImageView = itemView.findViewById(R.id.switchBackground)
    private val shimmerBackgrounds: ShimmerFrameLayout = itemView.findViewById(R.id.shimmerBackgrounds)

    private var backgroundAdapter: BackgroundPreviewAdapter? = null

    fun bind(state: CustomizeUiState) {
        if (backgroundAdapter == null) {
            backgroundAdapter = BackgroundPreviewAdapter(onAction)
            rvBackgrounds.layoutManager = LinearLayoutManager(
                rvBackgrounds.context,
                LinearLayoutManager.HORIZONTAL,
                false
            )
            rvBackgrounds.adapter = backgroundAdapter
            rvBackgrounds.setHasFixedSize(true)
            rvBackgrounds.itemAnimator = null
        }

        val hasBackground = state.config.hasBackground
        val canToggle = state.backgroundItems.size > 1

        CustomizeToggleUi.setToggleIcon(switchBackground, hasBackground)
        switchBackground.isEnabled = canToggle
        switchBackground.alpha = if (canToggle) 1f else 0.45f
        switchBackground.setOnClickListener(
            if (canToggle) {
                View.OnClickListener {
                    onAction(CustomizeAction.ToggleBackgroundEnabled(!hasBackground))
                }
            } else {
                null
            }
        )

        if (state.isBackgroundLoading) {
            rvBackgrounds.visibility = View.GONE
            shimmerBackgrounds.visibility = View.VISIBLE
            shimmerBackgrounds.startShimmer()
            return
        }

        shimmerBackgrounds.stopShimmer()
        shimmerBackgrounds.visibility = View.GONE
        rvBackgrounds.visibility = View.VISIBLE
        backgroundAdapter?.submitItems(
            items = state.backgroundItems,
            selectedBackgroundId = state.config.backgroundId,
            selectedBackgroundUri = state.config.backgroundUri
        )
    }
}
