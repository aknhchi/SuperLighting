package com.example.superlighting.ui.gallerypicker.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import coil3.request.crossfade
import com.example.superlighting.databinding.ItemGalleryPickerImageBinding

class GalleryPickerAdapter(
    private val onImageClick: (Uri) -> Unit
) : RecyclerView.Adapter<GalleryPickerAdapter.GalleryViewHolder>() {

    private var images: List<Uri> = emptyList()

    fun updateData(newImages: List<Uri>) {
        images = newImages
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GalleryViewHolder {
        val binding = ItemGalleryPickerImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GalleryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GalleryViewHolder, position: Int) {
        holder.bind(images[position])
    }

    override fun getItemCount(): Int = images.size

    inner class GalleryViewHolder(
        private val binding: ItemGalleryPickerImageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(uri: Uri) {
            binding.ivPhoto.load(uri) {
                crossfade(true)
                size(300, 300)
            }

            binding.root.setOnClickListener {
                onImageClick(uri)
            }
        }
    }
}
