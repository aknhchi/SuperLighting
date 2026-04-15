package com.example.superlighting.ui.backgroundlibrary.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.example.superlighting.databinding.ItemBackgroundLibraryBinding
import com.example.superlighting.domain.model.BackgroundItem
import timber.log.Timber

class BackgroundLibraryAdapter(
    private val onClick: (BackgroundItem) -> Unit,
    private val showLiveBadge: Boolean = false
) : PagingDataAdapter<BackgroundItem, BackgroundLibraryAdapter.BackgroundViewHolder>(DiffCallback()) {

    companion object {
        private const val REMOTE_TYPE_LIVE = 3
    }


    private var selectedBackgroundId: Int = -1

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

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BackgroundViewHolder {
        val binding = ItemBackgroundLibraryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BackgroundViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BackgroundViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class BackgroundViewHolder(
        private val binding: ItemBackgroundLibraryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: BackgroundItem?) {
            if (item == null) {
                showLoading(true)
                binding.vSelectedBorder.visibility = View.GONE
                binding.ivLiveBadge.visibility = View.GONE
                binding.root.setOnClickListener(null)
                return
            }

            binding.vSelectedBorder.visibility =
                if (item.id == selectedBackgroundId) View.VISIBLE else View.GONE
            binding.ivLiveBadge.visibility =
                if (showLiveBadge && item.remoteType == REMOTE_TYPE_LIVE) View.VISIBLE else View.GONE


            binding.imgBg.load(item.displayThumb) {
                crossfade(true)
                listener(
                    onStart = {
                        showLoading(true)
                    },
                    onSuccess = { _, _ ->
                        showLoading(false)
                    },
                    onError = { _, result ->
                        Timber.e(result.throwable, "Failed to load background ${item.id}")
                        showLoading(false)
                        binding.imgBg.setBackgroundColor(Color.GRAY)
                    }
                )
            }

            binding.root.setOnClickListener {
                onClick(item)
            }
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
