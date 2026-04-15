package com.example.superlighting.ui.customize.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.ui.customize.CustomizeAction

class AnimDirectionAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : RecyclerView.Adapter<AnimDirectionAdapter.VH>() {

    private val directions = AnimDirection.entries.toList()
    private var selected: AnimDirection = AnimDirection.CLOCKWISE

    fun update(selectedDir: AnimDirection) {
        selected = selectedDir
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = directions.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_anim_direction, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val direction = directions[position]
        val isSelected = direction == selected
        val context = holder.itemView.context

        holder.tvLabel.text = when (direction) {
            AnimDirection.CLOCKWISE -> context.getString(R.string.clockwise)
            AnimDirection.COUNTER_CLOCKWISE -> context.getString(R.string.anti_clockwise)
            AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> context.getString(R.string.tr_to_bl)
            AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> context.getString(R.string.bl_to_tr)
            AnimDirection.BOTTOM_TO_TOP -> context.getString(R.string.bottom_to_top)
            AnimDirection.TOP_TO_BOTTOM -> context.getString(R.string.top_to_bottom)
            AnimDirection.FLICKER -> context.getString(R.string.flicker)
            AnimDirection.SNAKE -> context.getString(R.string.snake)
        }
        bindDirectionIcon(holder.ivDirectionIcon, direction)

        holder.itemRoot.setBackgroundResource(
            if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
        )

        holder.itemRoot.setOnClickListener {
            onAction(CustomizeAction.SelectAnimDirection(direction))
        }
    }

    private fun bindDirectionIcon(iconView: ImageView, direction: AnimDirection) {
        val iconRes = when (direction) {
            AnimDirection.CLOCKWISE -> R.drawable.ic_clock
            AnimDirection.COUNTER_CLOCKWISE -> R.drawable.ic_anti_clock
            AnimDirection.TOP_RIGHT_TO_BOTTOM_LEFT -> R.drawable.ic_bottom_left
            AnimDirection.BOTTOM_LEFT_TO_TOP_RIGHT -> R.drawable.ic_top_right
            AnimDirection.BOTTOM_TO_TOP -> R.drawable.ic_to_top
            AnimDirection.TOP_TO_BOTTOM -> R.drawable.ic_top_to
            AnimDirection.FLICKER -> R.drawable.ic_flicker
            AnimDirection.SNAKE -> R.drawable.ic_snacke
        }
        iconView.setImageResource(iconRes)
        iconView.scaleX = 1f
        iconView.scaleY = 1f
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val itemRoot: View = view.findViewById(R.id.itemRoot)
        val ivDirectionIcon: ImageView = view.findViewById(R.id.ivDirectionIcon)
        val tvLabel: TextView = view.findViewById(R.id.tvLabel)
    }
}
