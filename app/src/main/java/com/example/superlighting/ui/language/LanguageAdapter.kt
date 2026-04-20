package com.example.superlighting.ui.language

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.databinding.ItemLanguageBinding

class LanguageAdapter(
    private val onItemClick: (LanguageItem) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder>() {

    private val items = mutableListOf<LanguageItem>()

    fun submitList(newItems: List<LanguageItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val binding = ItemLanguageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LanguageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LanguageViewHolder(
        private val binding: ItemLanguageBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: LanguageItem) {
            binding.tvLanguage.text = item.name
            binding.ivCheck.setImageResource(
                if (item.isSelected) {
                    R.drawable.radio_true
                } else {
                    R.drawable.radio_false
                }
            )

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
