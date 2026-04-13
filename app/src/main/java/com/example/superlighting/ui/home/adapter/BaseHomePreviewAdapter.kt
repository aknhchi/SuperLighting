package com.example.superlighting.ui.home.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.example.superlighting.databinding.ItemHomePreviewBinding
import com.example.superlighting.ui.home.model.HomePreviewItemUi

abstract class BaseHomePreviewAdapter(
    private val onItemClick: (HomePreviewItemUi) -> Unit,
    private val showEdgeLighting: Boolean,
    private val showBorderStyle: Boolean,
    private val showLiveBadge: Boolean,
    private val showDimOverlay: Boolean,
    private val waitImageLoadedToShowEdge: Boolean = false
) : ListAdapter<HomePreviewItemUi, BaseHomePreviewAdapter.HomePreviewViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HomePreviewViewHolder {
        val binding = ItemHomePreviewBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HomePreviewViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HomePreviewViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HomePreviewViewHolder(
        private val binding: ItemHomePreviewBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val edgeMarginPx by lazy {
            (4f * binding.root.resources.displayMetrics.density).toInt()
        }

        fun bind(item: HomePreviewItemUi) {
            binding.root.setOnClickListener { onItemClick(item) }
            val shouldDeferEdge = showEdgeLighting && waitImageLoadedToShowEdge

            if (showEdgeLighting) {
                binding.vOuterGradient.setColors(item.presetColors)
                binding.vOuterGradient.setBorderStyle(
                    if (showBorderStyle) item.borderStyleResId else 0
                )
                if (shouldDeferEdge) {
                    showEdge(false)
                } else {
                    showEdge(true)
                }
            } else {
                binding.vOuterGradient.setBorderStyle(0)
                showEdge(false)
            }
            updateInnerMargin(if (showEdgeLighting) edgeMarginPx else 0)

            binding.ivBorderStyle.setImageDrawable(null)
            binding.ivBorderStyle.visibility = View.GONE

            binding.tvLiveBadge.visibility =
                if (showLiveBadge || item.isLive) View.VISIBLE else View.GONE

            val thumb = item.backgroundThumb
            if (thumb.isBlank()) {
                binding.ivWallpaper.setImageDrawable(null)
                binding.ivWallpaper.visibility = View.GONE
                binding.vDimOverlay.visibility = View.GONE
                if (shouldDeferEdge) {
                    showEdge(false)
                }
                showLoading(false)
            } else {
                binding.ivWallpaper.setImageDrawable(null)
                binding.ivWallpaper.visibility = View.VISIBLE
                binding.vDimOverlay.visibility = if (showDimOverlay) View.VISIBLE else View.GONE
                showLoading(true)
                binding.ivWallpaper.load(thumb) {
                    crossfade(true)
                    listener(
                        onStart = {
                            showLoading(true)
                            if (shouldDeferEdge) {
                                showEdge(false)
                            }
                        },
                        onSuccess = { _, _ ->
                            showLoading(false)
                            if (shouldDeferEdge) {
                                showEdge(true)
                            }
                        },
                        onError = { _, _ ->
                            showLoading(false)
                            if (shouldDeferEdge) {
                                showEdge(false)
                            }
                        }
                    )
                }
            }
        }

        private fun showLoading(isLoading: Boolean) {
            if (isLoading) {
                binding.shimmerLayout.visibility = View.VISIBLE
                binding.shimmerLayout.startShimmer()
            } else {
                binding.shimmerLayout.stopShimmer()
                binding.shimmerLayout.visibility = View.GONE
            }
        }

        private fun showEdge(show: Boolean) {
            binding.vOuterGradient.visibility = if (show) View.VISIBLE else View.GONE
            binding.vOuterGradient.setEdgeEnabled(show)
        }

        private fun updateInnerMargin(target: Int) {
            val params = binding.layoutInner.layoutParams as ViewGroup.MarginLayoutParams
            if (params.leftMargin == target &&
                params.topMargin == target &&
                params.rightMargin == target &&
                params.bottomMargin == target
            ) {
                return
            }

            params.leftMargin = target
            params.topMargin = target
            params.rightMargin = target
            params.bottomMargin = target
            binding.layoutInner.layoutParams = params
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<HomePreviewItemUi>() {
        override fun areItemsTheSame(oldItem: HomePreviewItemUi, newItem: HomePreviewItemUi): Boolean {
            return oldItem.itemId == newItem.itemId && oldItem.sectionType == newItem.sectionType
        }

        override fun areContentsTheSame(oldItem: HomePreviewItemUi, newItem: HomePreviewItemUi): Boolean {
            return oldItem == newItem
        }
    }
}
