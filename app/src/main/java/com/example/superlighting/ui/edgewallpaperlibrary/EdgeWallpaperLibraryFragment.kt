package com.example.superlighting.ui.edgewallpaperlibrary

import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentEdgeWallpaperLibraryBinding
import com.example.superlighting.ui.edgewallpaperlibrary.adapter.EdgeWallpaperLibraryAdapter
import com.example.superlighting.util.setTextColorGradient
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EdgeWallpaperLibraryFragment : BaseFragment<FragmentEdgeWallpaperLibraryBinding>(
    FragmentEdgeWallpaperLibraryBinding::inflate
) {

    private val viewModel: EdgeWallpaperLibraryViewModel by viewModels()
    private lateinit var edgeWallpaperAdapter: EdgeWallpaperLibraryAdapter

    override fun initView() {
        initAdapter()
        binding.tvAppName.setTextColorGradient()
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.ivTop.setOnClickListener {
            binding.ivTop.visibility = View.GONE
            binding.rvTheme.smoothScrollToPosition(0)
        }

        binding.rvTheme.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val layoutManager = recyclerView.layoutManager as? GridLayoutManager ?: return
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                binding.ivTop.visibility = if (lastVisible >= 15) View.VISIBLE else View.GONE
            }
        })
    }

    private var loadingDialog: com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog? = null

    override fun observeData() {
        collectFlowSafely(viewModel.selectedBackgroundId) { selectedId ->
            edgeWallpaperAdapter.updateSelectedBackground(selectedId)
        }

        collectFlowSafely(viewModel.events) { event ->
            when (event) {
                EdgeWallpaperLibraryUiEvent.Close -> {
                    findNavController().popBackStack()
                }

                EdgeWallpaperLibraryUiEvent.OpenPreviewEdgeWallpaper -> {
                    safeNav(com.example.superlighting.R.id.action_edge_wallpaper_library_to_preview_edge_wallpaper)
                }

                EdgeWallpaperLibraryUiEvent.ShowLoading -> {
                    if (loadingDialog?.isAdded != true) {
                        loadingDialog = com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog()
                        loadingDialog?.show(parentFragmentManager, com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog.TAG)
                    }
                }

                EdgeWallpaperLibraryUiEvent.DismissLoading -> {
                    loadingDialog?.dismissAllowingStateLoss()
                    loadingDialog = null
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.backgroundsPagingFlow.collectLatest(edgeWallpaperAdapter::submitData)
            }
        }

        collectFlowSafely(viewModel.edgeStylePoolsState) { pools ->
            if (pools != null) {
                edgeWallpaperAdapter.updateStylePools(
                    colorPools = pools.colorPools,
                    borderStyleResIds = pools.borderStyleResIds
                )
            }
        }
    }

    private fun initAdapter() {
        edgeWallpaperAdapter = EdgeWallpaperLibraryAdapter(viewModel::onBackgroundSelected)

        binding.rvTheme.apply {
            layoutManager = GridLayoutManager(context, 3, GridLayoutManager.VERTICAL, false)
            adapter = edgeWallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        edgeWallpaperAdapter.addLoadStateListener { loadState ->
            val isInitialLoading = loadState.refresh is LoadState.Loading && edgeWallpaperAdapter.itemCount == 0

            binding.lvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvWait.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.rvTheme.visibility = if (isInitialLoading) View.INVISIBLE else View.VISIBLE
        }
    }
}
