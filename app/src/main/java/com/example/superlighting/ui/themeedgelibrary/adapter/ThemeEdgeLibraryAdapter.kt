package com.example.superlighting.ui.themeedgelibrary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.databinding.ItemThemeEdgeLibraryBinding
import com.example.superlighting.ui.themeedgelibrary.model.ThemeEdgeLibraryItemUi

class ThemeEdgeLibraryAdapter(
    private val onItemClick: (ThemeEdgeLibraryItemUi) -> Unit
) : ListAdapter<ThemeEdgeLibraryItemUi, ThemeEdgeLibraryAdapter.ThemeEdgeLibraryViewHolder>(DiffCallback()) {

    companion object {
        private const val ITEM_SHIMMER_DELAY_MS = 120L
    }

    private var selectedItemId: Long? = null
    private val revealedItemIds = HashSet<Long>()

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return getItem(position).itemId
    }

    fun updateSelectedItem(selectedId: Long?) {
        val previousId = selectedItemId
        selectedItemId = selectedId
        if (previousId == selectedId) return

        currentList.indexOfFirst { it.itemId == previousId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)

        currentList.indexOfFirst { it.itemId == selectedId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ThemeEdgeLibraryViewHolder {
        val binding = ItemThemeEdgeLibraryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ThemeEdgeLibraryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ThemeEdgeLibraryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: ThemeEdgeLibraryViewHolder) {
        holder.onRecycled()
        super.onViewRecycled(holder)
    }

    inner class ThemeEdgeLibraryViewHolder(
        private val binding: ItemThemeEdgeLibraryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private var bindToken: Int = 0
        private var revealRunnable: Runnable? = null

        fun bind(item: ThemeEdgeLibraryItemUi) {
            val currentToken = ++bindToken
            revealRunnable?.let(binding.root::removeCallbacks)
            revealRunnable = null

            binding.root.setOnClickListener { onItemClick(item) }

            binding.vOuterGradient.setEdgeEnabled(true)
            binding.vOuterGradient.setColors(item.colors)
            binding.vOuterGradient.setBorderStyle(item.borderStyleResId)

            binding.vSelectedBorder.visibility =
                if (item.itemId == selectedItemId) View.VISIBLE else View.GONE

            if (revealedItemIds.contains(item.itemId)) {
                showLoading(false)
                showEdge(true)
                return
            }

            showEdge(false)
            showLoading(true)

            val runnable = Runnable {
                if (bindToken == currentToken) {
                    revealedItemIds.add(item.itemId)
                    showLoading(false)
                    showEdge(true)
                }
            }
            revealRunnable = runnable
            binding.root.postDelayed(runnable, ITEM_SHIMMER_DELAY_MS)
        }

        fun onRecycled() {
            bindToken++
            revealRunnable?.let(binding.root::removeCallbacks)
            revealRunnable = null
            showLoading(false)
            showEdge(false)
        }

        private fun showLoading(isLoading: Boolean) {
            binding.shimmerLayout.visibility = if (isLoading) View.VISIBLE else View.GONE
            if (isLoading) {
                binding.shimmerLayout.startShimmer()
            } else {
                binding.shimmerLayout.stopShimmer()
            }
        }

        private fun showEdge(show: Boolean) {
            binding.vOuterGradient.visibility = if (show) View.VISIBLE else View.GONE
            binding.vOuterGradient.setEdgeEnabled(show)
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<ThemeEdgeLibraryItemUi>() {
        override fun areItemsTheSame(
            oldItem: ThemeEdgeLibraryItemUi,
            newItem: ThemeEdgeLibraryItemUi
        ): Boolean {
            return oldItem.itemId == newItem.itemId
        }

        override fun areContentsTheSame(
            oldItem: ThemeEdgeLibraryItemUi,
            newItem: ThemeEdgeLibraryItemUi
        ): Boolean {
            return oldItem == newItem
        }
    }
}
