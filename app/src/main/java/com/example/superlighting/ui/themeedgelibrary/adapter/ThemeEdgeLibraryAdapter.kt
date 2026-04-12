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

    private var selectedItemId: Long? = null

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

    inner class ThemeEdgeLibraryViewHolder(
        private val binding: ItemThemeEdgeLibraryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ThemeEdgeLibraryItemUi) {
            binding.root.setOnClickListener { onItemClick(item) }

            binding.vOuterGradient.setEdgeEnabled(true)
            binding.vOuterGradient.setColors(item.colors)
            binding.vOuterGradient.setBorderStyle(item.borderStyleResId)

            binding.vSelectedBorder.visibility =
                if (item.itemId == selectedItemId) View.VISIBLE else View.GONE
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
