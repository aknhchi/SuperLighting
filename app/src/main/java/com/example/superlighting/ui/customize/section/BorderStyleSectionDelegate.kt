package com.example.superlighting.ui.customize.section

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.R
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.ui.customize.CustomizeAction
import com.example.superlighting.ui.customize.CustomizeUiState

/**
 * Delegate xử lý section Border Style trong màn Customize.
 * - Build/update tabs theo category
 * - Grid max 3 rows ngang, vuốt ngang nếu nhiều items
 * - Emit action qua callback, không chứa business logic
 */
class BorderStyleSectionDelegate(
    private val onAction: (CustomizeAction) -> Unit
) {

    private var styleAdapter: BorderStyleGridAdapter? = null

    fun bind(
        layoutTabs: LinearLayout,
        rvStyles: RecyclerView,
        state: CustomizeUiState
    ) {
        bindTabs(layoutTabs, state)
        bindGrid(rvStyles, state)
    }

    private fun bindTabs(layoutTabs: LinearLayout, state: CustomizeUiState) {
        if (layoutTabs.childCount == 0) {
            state.borderStyleCategories.forEach { cat ->
                val tv = TextView(layoutTabs.context).apply {
                    text = cat
                    textSize = 10f
                    setPadding(24, 6, 24, 6)
                    setOnClickListener {
                        onAction(CustomizeAction.SelectBorderStyleCategory(cat))
                    }
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 12 }
                layoutTabs.addView(tv, params)
            }
        }

        layoutTabs.children.forEachIndexed { i, child ->
            val tv = child as? TextView ?: return@forEachIndexed
            val isActive =
                state.borderStyleCategories.getOrNull(i) == state.selectedBorderStyleCategory
            tv.setBackgroundResource(
                if (isActive) R.drawable.bg_tab_active else R.drawable.bg_tab_inactive
            )
            tv.setTextColor(
                ContextCompat.getColor(
                    tv.context,
                    if (isActive) R.color.neutral_900 else R.color.neutral_200
                )
            )
        }
    }

    private fun bindGrid(rvStyles: RecyclerView, state: CustomizeUiState) {
        if (styleAdapter == null) {
            styleAdapter = BorderStyleGridAdapter(onAction)
            // 3 rows, scroll horizontal
            rvStyles.layoutManager = GridLayoutManager(
                rvStyles.context, 3, GridLayoutManager.HORIZONTAL, false
            )
            rvStyles.adapter = styleAdapter
            rvStyles.setHasFixedSize(true)
            rvStyles.itemAnimator = null
        }
        styleAdapter?.update(state.borderStyleItems, state.config.borderStyleId)
    }
}

/**
 * Sub-adapter cho grid Border Style.
 * Hiển thị icon SVG + trạng thái selected.
 */
class BorderStyleGridAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : RecyclerView.Adapter<BorderStyleGridAdapter.VH>() {

    private var items: List<BorderStyleItem> = emptyList()
    private var selectedId: Int = 0

    fun update(items: List<BorderStyleItem>, selected: Int) {
        this.items = items
        this.selectedId = selected
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_border_style, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val isSelected = item.id == selectedId

        holder.ivIcon.setImageResource(item.iconResId)
        holder.itemRoot.setBackgroundResource(
            if (isSelected) R.drawable.bg_item_selected else R.drawable.bg_item_default
        )
        holder.itemRoot.setOnClickListener {
            onAction(CustomizeAction.SelectBorderStyle(item.id))
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val itemRoot: View = view.findViewById(R.id.itemRoot)
        val ivIcon: ImageView = view.findViewById(R.id.ivStyleIcon)
    }
}
