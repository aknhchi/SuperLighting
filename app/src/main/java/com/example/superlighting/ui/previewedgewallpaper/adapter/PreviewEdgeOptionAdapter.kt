package com.example.superlighting.ui.previewedgewallpaper.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.databinding.ItemPreviewEdgeOptionBinding
import com.example.superlighting.ui.previewedgewallpaper.PreviewEdgeOptionUi

class PreviewEdgeOptionAdapter(
    private val onClick: (PreviewEdgeOptionUi) -> Unit
) : ListAdapter<PreviewEdgeOptionUi, PreviewEdgeOptionAdapter.EdgeOptionViewHolder>(DiffCallback()) {

    private var selectedItemId: Long? = null

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).itemId

    fun updateSelection(itemId: Long?) {
        val oldId = selectedItemId
        selectedItemId = itemId
        if (oldId == itemId) return

        currentList.indexOfFirst { it.itemId == oldId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)

        currentList.indexOfFirst { it.itemId == itemId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EdgeOptionViewHolder {
        val binding = ItemPreviewEdgeOptionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EdgeOptionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EdgeOptionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class EdgeOptionViewHolder(
        private val binding: ItemPreviewEdgeOptionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PreviewEdgeOptionUi) {
            binding.vEdge.setEdgeEnabled(true)
            binding.vEdge.setColors(item.colors)
            binding.vEdge.setBorderStyle(item.borderStyleResId)
            binding.vSelectedBorder.visibility =
                if (item.itemId == selectedItemId) View.VISIBLE else View.INVISIBLE

            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<PreviewEdgeOptionUi>() {
        override fun areItemsTheSame(oldItem: PreviewEdgeOptionUi, newItem: PreviewEdgeOptionUi): Boolean {
            return oldItem.itemId == newItem.itemId
        }

        override fun areContentsTheSame(oldItem: PreviewEdgeOptionUi, newItem: PreviewEdgeOptionUi): Boolean {
            return oldItem == newItem
        }
    }
}
