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
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter

/**
 * Delegate xử lý section Border Style trong màn Customize.
 * - Build/update tabs theo category
 * - Grid max 3 rows ngang, vuốt ngang nếu nhiều items
 * - Emit action qua callback, không chứa business logic
 */
class BorderStyleSectionDelegate(
    private val onAction: (CustomizeAction) -> Unit,
    private val viewPool: RecyclerView.RecycledViewPool? = null
) {

    private var layoutManagerTabs: androidx.recyclerview.widget.LinearLayoutManager? = null
    private var tabsAdapter: BorderStyleTabsAdapter? = null
    private var styleAdapter: BorderStyleGridAdapter? = null

    fun bind(
        layoutTabs: RecyclerView,
        rvStyles: RecyclerView,
        state: CustomizeUiState
    ) {
        bindTabs(layoutTabs, state)
        bindGrid(rvStyles, state)
    }

    private fun bindTabs(layoutTabs: RecyclerView, state: CustomizeUiState) {
        if (layoutManagerTabs == null) {
            layoutManagerTabs = androidx.recyclerview.widget.LinearLayoutManager(layoutTabs.context, RecyclerView.HORIZONTAL, false)
            layoutTabs.layoutManager = layoutManagerTabs
        }
        if (tabsAdapter == null) {
            tabsAdapter = BorderStyleTabsAdapter(onAction)
            layoutTabs.adapter = tabsAdapter
            layoutTabs.itemAnimator = null
        }
        tabsAdapter?.setSelectedCategory(state.selectedBorderStyleCategory)
        tabsAdapter?.submitList(state.borderStyleCategories)
    }

    private fun bindGrid(rvStyles: RecyclerView, state: CustomizeUiState) {
        if (styleAdapter == null) {
            styleAdapter = BorderStyleGridAdapter(onAction)
            // 3 rows, scroll horizontal
            rvStyles.layoutManager = GridLayoutManager(
                rvStyles.context, 3, GridLayoutManager.HORIZONTAL, false
            ).apply {
                initialPrefetchItemCount = 12
            }
            if (viewPool != null) {
                rvStyles.setRecycledViewPool(viewPool)
            }
            rvStyles.adapter = styleAdapter
            // wrap_content + data thay đổi sau lần đo đầu cần re-measure chiều cao
            rvStyles.setHasFixedSize(false)
            rvStyles.itemAnimator = null
            rvStyles.isNestedScrollingEnabled = false
        }
        styleAdapter?.setSelectedId(state.config.borderStyleId)
        styleAdapter?.submitList(state.borderStyleItems)
    }
}

/**
 * Sub-adapter cho grid Border Style.
 * Hiện thực ListAdapter + DiffUtil để bind data trơn tru, view tái sử dụng an toàn.
 */
class BorderStyleGridAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : ListAdapter<BorderStyleItem, BorderStyleGridAdapter.VH>(BorderStyleDiffCallback()) {

    private var selectedId: Int = 0

    fun setSelectedId(selected: Int) {
        if (this.selectedId != selected) {
            this.selectedId = selected
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_border_style, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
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

class BorderStyleDiffCallback : DiffUtil.ItemCallback<BorderStyleItem>() {
    override fun areItemsTheSame(oldItem: BorderStyleItem, newItem: BorderStyleItem): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: BorderStyleItem, newItem: BorderStyleItem): Boolean {
        return oldItem.iconResId == newItem.iconResId
    }
}

class BorderStyleTabsAdapter(
    private val onAction: (CustomizeAction) -> Unit
) : ListAdapter<String, BorderStyleTabsAdapter.TabVH>(object : DiffUtil.ItemCallback<String>() {
    override fun areItemsTheSame(oldItem: String, newItem: String) = oldItem == newItem
    override fun areContentsTheSame(oldItem: String, newItem: String) = oldItem == newItem
}) {

    private var selectedCategory: String = ""

    fun setSelectedCategory(cat: String) {
        if (selectedCategory != cat) {
            selectedCategory = cat
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TabVH {
        val tv = TextView(parent.context).apply {
            layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 12 }
            textSize = 10f
            setPadding(24, 6, 24, 6)
        }
        return TabVH(tv)
    }

    override fun onBindViewHolder(holder: TabVH, position: Int) {
        val cat = getItem(position)
        val isActive = cat == selectedCategory
        holder.tv.text = cat
        holder.tv.setBackgroundResource(
            if (isActive) R.drawable.bg_tab_active else R.drawable.bg_tab_inactive
        )
        holder.tv.setTextColor(
            ContextCompat.getColor(
                holder.tv.context,
                if (isActive) R.color.neutral_900 else R.color.neutral_200
            )
        )
        holder.tv.setOnClickListener {
            onAction(CustomizeAction.SelectBorderStyleCategory(cat))
        }
    }

    class TabVH(val tv: TextView) : RecyclerView.ViewHolder(tv)
}
