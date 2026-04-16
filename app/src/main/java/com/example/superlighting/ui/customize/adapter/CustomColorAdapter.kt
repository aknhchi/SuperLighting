package com.example.superlighting.ui.customize.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R

class CustomColorAdapter(
    private val onAddClicked: () -> Unit,
    private val onRemoveClicked: (Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var colors: List<Int> = emptyList()

    private val VIEW_TYPE_ADD = 0
    private val VIEW_TYPE_COLOR = 1

    fun updateList(newColors: List<Int>) {
        this.colors = newColors
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return if (position == 0) VIEW_TYPE_ADD else VIEW_TYPE_COLOR
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_custom_color_node, parent, false)
        return ColorViewHolder(view)
    }

    override fun getItemCount(): Int = colors.size + 1

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val colorHolder = holder as ColorViewHolder
        if (getItemViewType(position) == VIEW_TYPE_ADD) {
            colorHolder.ivAddColor.visibility = View.VISIBLE
            colorHolder.flColorItem.visibility = View.GONE
            colorHolder.ivDeleteBadge.visibility = View.GONE

            // Apply a multi-color gradient programmatically to ivAddColor if needed, 
            // or rely on the xml bg_hue_gradient background.
            // For a rainbow wheel, we can set a SweepGradient or use the hue linear gradient.
            colorHolder.ivAddColor.setOnClickListener { onAddClicked() }
        } else {
            colorHolder.ivAddColor.visibility = View.GONE
            colorHolder.flColorItem.visibility = View.VISIBLE
            colorHolder.ivDeleteBadge.visibility = View.VISIBLE

            val color = colors[position - 1]
            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            colorHolder.vColor.background = drawable

            colorHolder.ivDeleteBadge.setOnClickListener {
                onRemoveClicked(position - 1)
            }
        }
    }

    inner class ColorViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val flColorItem: View = view.findViewById(R.id.flColorItem)
        val vColor: View = view.findViewById(R.id.vColor)
        val ivDeleteBadge: ImageView = view.findViewById(R.id.ivDeleteBadge)
        val ivAddColor: ImageView = view.findViewById(R.id.ivAddColor)
    }
}
