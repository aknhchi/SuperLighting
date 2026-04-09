package com.example.superlighting.ui.customize.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BackgroundItemType
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.customize.CustomizeAction

class BackgroundPreviewAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : ListAdapter<BackgroundItem, RecyclerView.ViewHolder>(BackgroundPreviewDiff()) {

    companion object {
        private const val VIEW_TYPE_GALLERY = 0
        private const val VIEW_TYPE_REMOTE = 1
        private const val VIEW_TYPE_MORE = 2
    }

    private var selectedId: Int = EdgeLightingConfig.BACKGROUND_NONE_ID
    private var selectedUri: String = ""

    fun submitItems(
        items: List<BackgroundItem>,
        selectedBackgroundId: Int,
        selectedBackgroundUri: String
    ) {
        val selectionChanged =
            selectedId != selectedBackgroundId || selectedUri != selectedBackgroundUri
        selectedId = selectedBackgroundId
        selectedUri = selectedBackgroundUri
        submitList(items) {
            if (selectionChanged) {
                notifyDataSetChanged()
            }
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position).itemType) {
            BackgroundItemType.GALLERY -> VIEW_TYPE_GALLERY
            BackgroundItemType.REMOTE -> VIEW_TYPE_REMOTE
            BackgroundItemType.MORE -> VIEW_TYPE_MORE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_GALLERY -> GalleryViewHolder(
                inflater.inflate(R.layout.item_background_gallery, parent, false)
            )
            VIEW_TYPE_MORE -> MoreViewHolder(
                inflater.inflate(R.layout.item_background_more, parent, false)
            )
            else -> RemoteViewHolder(
                inflater.inflate(R.layout.item_background, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is GalleryViewHolder -> holder.bind(getItem(position))
            is RemoteViewHolder -> holder.bind(getItem(position), getItem(position).id == selectedId)
            is MoreViewHolder -> holder.bind(getItem(position))
        }
    }

    inner class GalleryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivGalleryPreview: ImageView = itemView.findViewById(R.id.ivGalleryPreview)
        private val layoutGalleryPlaceholder: LinearLayout =
            itemView.findViewById(R.id.layoutGalleryPlaceholder)
        private val vSelectedBorder: View = itemView.findViewById(R.id.vSelectedBorder)

        fun bind(item: BackgroundItem) {
            val hasCustomPreview = item.displayThumb.isNotBlank()
            layoutGalleryPlaceholder.visibility = if (hasCustomPreview) View.GONE else View.VISIBLE
            ivGalleryPreview.visibility = if (hasCustomPreview) View.VISIBLE else View.GONE

            if (hasCustomPreview) {
                ivGalleryPreview.load(item.displayThumb)
            } else {
                ivGalleryPreview.setImageDrawable(null)
            }

            vSelectedBorder.visibility = if (
                selectedId == EdgeLightingConfig.BACKGROUND_CUSTOM_ID && selectedUri.isNotBlank()
            ) {
                View.VISIBLE
            } else {
                View.INVISIBLE
            }

            itemView.setOnClickListener {
                onAction(CustomizeAction.OpenGallery)
            }
        }
    }

    inner class MoreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCount: TextView = itemView.findViewById(R.id.tvMoreCount)

        fun bind(item: BackgroundItem) {
            tvCount.text = item.badgeText
            itemView.setOnClickListener {
                onAction(CustomizeAction.OpenBackgroundLibrary)
            }
        }
    }

    inner class RemoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivBackground: ImageView = itemView.findViewById(R.id.ivBackground)
        private val vSelectedBorder: View = itemView.findViewById(R.id.vSelectedBorder)

        fun bind(item: BackgroundItem, isSelected: Boolean) {
            if (item.thumbnailResId != 0) {
                ivBackground.load(item.thumbnailResId)
            } else {
                ivBackground.load(item.displayThumb)
            }
            vSelectedBorder.visibility = if (isSelected) View.VISIBLE else View.INVISIBLE

            itemView.setOnClickListener {
                onAction(CustomizeAction.SelectBackground(item.id))
            }
        }
    }

    private class BackgroundPreviewDiff : DiffUtil.ItemCallback<BackgroundItem>() {
        override fun areItemsTheSame(oldItem: BackgroundItem, newItem: BackgroundItem): Boolean {
            return oldItem.id == newItem.id && oldItem.itemType == newItem.itemType
        }

        override fun areContentsTheSame(oldItem: BackgroundItem, newItem: BackgroundItem): Boolean {
            return oldItem == newItem
        }
    }
}
