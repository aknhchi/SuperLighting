package com.example.superlighting.ui.previewedgewallpaper.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.example.superlighting.databinding.ItemPreviewWallpaperOptionBinding
import com.example.superlighting.ui.previewedgewallpaper.PreviewWallpaperOptionUi

class PreviewWallpaperOptionAdapter(
    private val onClick: (PreviewWallpaperOptionUi) -> Unit
) : ListAdapter<PreviewWallpaperOptionUi, PreviewWallpaperOptionAdapter.WallpaperOptionViewHolder>(DiffCallback()) {

    private var selectedId: Int? = null

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).id.toLong()

    fun updateSelection(id: Int?) {
        val oldId = selectedId
        selectedId = id
        if (oldId == id) return

        currentList.indexOfFirst { it.id == oldId }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)

        currentList.indexOfFirst { it.id == id }
            .takeIf { it >= 0 }
            ?.let(::notifyItemChanged)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WallpaperOptionViewHolder {
        val binding = ItemPreviewWallpaperOptionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return WallpaperOptionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WallpaperOptionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class WallpaperOptionViewHolder(
        private val binding: ItemPreviewWallpaperOptionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PreviewWallpaperOptionUi) {
            binding.ivWallpaper.load(item.thumbSource)
            binding.vSelectedBorder.visibility =
                if (item.id == selectedId) View.VISIBLE else View.INVISIBLE

            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<PreviewWallpaperOptionUi>() {
        override fun areItemsTheSame(
            oldItem: PreviewWallpaperOptionUi,
            newItem: PreviewWallpaperOptionUi
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: PreviewWallpaperOptionUi,
            newItem: PreviewWallpaperOptionUi
        ): Boolean {
            return oldItem == newItem
        }
    }
}
