package com.example.superlighting.ui.themeedgelibrary

import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentThemeEdgeLibraryBinding
import com.example.superlighting.ui.themeedgelibrary.adapter.ThemeEdgeLibraryAdapter
import com.example.superlighting.util.gone
import com.example.superlighting.util.invisible
import com.example.superlighting.util.setOnSingleClickListener
import com.example.superlighting.util.setTextColorGradient
import com.example.superlighting.util.visible
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ThemeEdgeLibraryFragment : BaseFragment<FragmentThemeEdgeLibraryBinding>(
    FragmentThemeEdgeLibraryBinding::inflate
) {

    private val viewModel: ThemeEdgeLibraryViewModel by viewModels()

    private val edgeAdapter by lazy {
        ThemeEdgeLibraryAdapter(viewModel::onEdgeSelected)
    }

    override fun initView() {
        initAdapter()
        binding.tvAppName.setTextColorGradient()
        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.ivTop.setOnSingleClickListener {
            binding.ivTop.gone()
            binding.rvTheme.smoothScrollToPosition(0)
        }

        binding.rvTheme.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val layoutManager = recyclerView.layoutManager as? GridLayoutManager ?: return
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                if (lastVisible >= 15) {
                    binding.ivTop.visible()
                } else {
                    binding.ivTop.gone()
                }
            }
        })
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            edgeAdapter.submitList(state.items)
            edgeAdapter.updateSelectedItem(state.selectedItemId)

            val isInitialLoading = state.isLoading && state.items.isEmpty()
            if (isInitialLoading) {
                binding.lvLoading.visible()
                binding.tvLoading.visible()
                binding.tvWait.visible()
                binding.rvTheme.invisible()
            } else {
                binding.lvLoading.gone()
                binding.tvLoading.gone()
                binding.tvWait.gone()
                binding.rvTheme.visible()
            }
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                ThemeEdgeLibraryUiEvent.Close -> {
                    findNavController().popBackStack()
                }

                ThemeEdgeLibraryUiEvent.OpenPreviewEdge -> {
                    safeNav(com.example.superlighting.R.id.action_theme_edge_library_to_preview_edge)
                }
            }
        }
    }

    private fun initAdapter() {
        binding.rvTheme.apply {
            layoutManager = GridLayoutManager(context, 3, GridLayoutManager.VERTICAL, false)
            adapter = edgeAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }
    }
}
