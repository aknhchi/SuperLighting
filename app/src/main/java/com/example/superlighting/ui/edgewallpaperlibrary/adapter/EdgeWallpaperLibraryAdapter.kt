package com.example.superlighting.ui.edgewallpaperlibrary.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.example.superlighting.databinding.ItemEdgeWallpaperLibraryBinding
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.engine.EdgeLightingConfig
import timber.log.Timber

class EdgeWallpaperLibraryAdapter(
    private val onClick: (BackgroundItem) -> Unit
) : PagingDataAdapter<BackgroundItem, EdgeWallpaperLibraryAdapter.EdgeWallpaperViewHolder>(DiffCallback()) {

    private data class ItemEdgeStyle(
        val colors: List<Int>,
        val borderStyleResId: Int
    )

    companion object {
        private const val COLOR_SEED = 0x7A3C5B21
        private const val BORDER_SEED = 0x1F9D72C4
    }

    private var selectedBackgroundId: Int = -1
    private var colorPools: List<List<Int>> = listOf(EdgeLightingConfig().colors)
    private var borderStyleResIds: List<Int> = listOf(0)

    fun updateSelectedBackground(selectedId: Int) {
        val previousId = selectedBackgroundId
        selectedBackgroundId = selectedId
        if (previousId == selectedId) return

        snapshot().items.indexOfFirst { it.id == previousId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)

        snapshot().items.indexOfFirst { it.id == selectedId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)
    }

    fun updateStylePools(
        colorPools: List<List<Int>>,
        borderStyleResIds: List<Int>
    ) {
        val normalizedColors = colorPools.ifEmpty { listOf(EdgeLightingConfig().colors) }
        val normalizedBorders = borderStyleResIds.ifEmpty { listOf(0) }

        if (this.colorPools == normalizedColors && this.borderStyleResIds == normalizedBorders) return

        this.colorPools = normalizedColors
        this.borderStyleResIds = normalizedBorders
        notifyItemRangeChanged(0, itemCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EdgeWallpaperViewHolder {
        val binding = ItemEdgeWallpaperLibraryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EdgeWallpaperViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EdgeWallpaperViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class EdgeWallpaperViewHolder(
        private val binding: ItemEdgeWallpaperLibraryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: BackgroundItem?) {
            if (item == null) {
                showLoading(true)
                showEdge(false)
                binding.imgBg.setImageDrawable(null)
                binding.vSelectedBorder.visibility = View.GONE
                binding.root.setOnClickListener(null)
                return
            }

            binding.vSelectedBorder.visibility =
                if (item.id == selectedBackgroundId) View.VISIBLE else View.GONE

            val style = resolveStyle(item.id)
            binding.vOuterGradient.setColors(style.colors)
            binding.vOuterGradient.setBorderStyle(style.borderStyleResId)

            val thumb = item.displayThumb
            if (thumb.isBlank()) {
                showLoading(true)
                showEdge(false)
                binding.imgBg.setImageDrawable(null)
                binding.root.setOnClickListener { onClick(item) }
                return
            }

            showLoading(true)
            showEdge(false)
            binding.imgBg.setImageDrawable(null)
            binding.imgBg.setBackgroundColor(Color.TRANSPARENT)
            binding.imgBg.load(thumb) {
                crossfade(true)
                listener(
                    onStart = {
                        showLoading(true)
                        showEdge(false)
                    },
                    onSuccess = { _, _ ->
                        showLoading(false)
                        showEdge(true)
                    },
                    onError = { _, result ->
                        Timber.e(result.throwable, "Failed to load edge wallpaper ${item.id}")
                        binding.imgBg.setBackgroundColor(Color.GRAY)
                        showLoading(false)
                        showEdge(false)
                    }
                )
            }

            binding.root.setOnClickListener { onClick(item) }
        }

        private fun resolveStyle(backgroundId: Int): ItemEdgeStyle {
            val colorIndex = deterministicIndex(backgroundId, COLOR_SEED, colorPools.size)
            val borderIndex = deterministicIndex(backgroundId, BORDER_SEED, borderStyleResIds.size)
            return ItemEdgeStyle(
                colors = colorPools[colorIndex],
                borderStyleResId = borderStyleResIds[borderIndex]
            )
        }

        private fun deterministicIndex(id: Int, seed: Int, size: Int): Int {
            if (size <= 1) return 0
            val mixed = mix32(id xor seed)
            return (mixed.toUInt() % size.toUInt()).toInt()
        }

        private fun mix32(value: Int): Int {
            var x = value
            x = x xor (x ushr 16)
            x *= 0x7FEB352D
            x = x xor (x ushr 15)
            x *= 0x846CA68B.toInt()
            x = x xor (x ushr 16)
            return x
        }

        private fun showEdge(show: Boolean) {
            binding.vOuterGradient.visibility = if (show) View.VISIBLE else View.GONE
            binding.vOuterGradient.setEdgeEnabled(show)
        }

        private fun showLoading(isLoading: Boolean) {
            binding.shimmerLayout.visibility = if (isLoading) View.VISIBLE else View.GONE
            if (isLoading) {
                binding.shimmerLayout.startShimmer()
            } else {
                binding.shimmerLayout.stopShimmer()
            }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<BackgroundItem>() {
        override fun areItemsTheSame(oldItem: BackgroundItem, newItem: BackgroundItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BackgroundItem, newItem: BackgroundItem): Boolean {
            return oldItem == newItem
        }
    }
}
