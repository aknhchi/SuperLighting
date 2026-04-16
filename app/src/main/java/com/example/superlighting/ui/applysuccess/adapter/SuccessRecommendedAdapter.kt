package com.example.superlighting.ui.applysuccess.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.example.superlighting.databinding.ItemSuccessRecommendedBinding
import com.example.superlighting.domain.model.BackgroundItem

class SuccessRecommendedAdapter(
    private val onClick: (BackgroundItem) -> Unit
) : ListAdapter<BackgroundItem, SuccessRecommendedAdapter.RecommendedViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecommendedViewHolder {
        val binding = ItemSuccessRecommendedBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecommendedViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecommendedViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RecommendedViewHolder(
        private val binding: ItemSuccessRecommendedBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: BackgroundItem) {
            binding.ivThumb.load(item.displayThumb)
            binding.root.setOnClickListener { onClick(item) }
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
