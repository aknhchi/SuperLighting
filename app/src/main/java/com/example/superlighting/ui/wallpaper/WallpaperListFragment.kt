package com.example.superlighting.ui.wallpaper

import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentWallpaperListBinding
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.ui.backgroundlibrary.adapter.BackgroundLibraryAdapter
import com.example.superlighting.ui.previewwallpaper.PreviewWallpaperNav
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WallpaperListFragment : BaseFragment<FragmentWallpaperListBinding>(
    FragmentWallpaperListBinding::inflate
) {

    companion object {
        private const val ARG_REMOTE_TYPE = "arg_remote_type"

        fun newInstance(remoteType: Int): WallpaperListFragment {
            return WallpaperListFragment().apply {
                arguments = android.os.Bundle().apply {
                    putInt(ARG_REMOTE_TYPE, remoteType)
                }
            }
        }
    }

    private val viewModel: WallpaperListViewModel by viewModels()
    private lateinit var wallpaperAdapter: BackgroundLibraryAdapter

    override fun initView() {
        wallpaperAdapter = BackgroundLibraryAdapter(
            onClick = ::onWallpaperClicked,
            showLiveBadge = true
        )
        binding.rvWallpaper.apply {
            layoutManager = GridLayoutManager(context, 3, GridLayoutManager.VERTICAL, false)
            adapter = wallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        wallpaperAdapter.addLoadStateListener { loadState ->
            val isInitialLoading =
                loadState.refresh is LoadState.Loading && wallpaperAdapter.itemCount == 0
            binding.lvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvLoading.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.tvWait.visibility = if (isInitialLoading) View.VISIBLE else View.GONE
            binding.rvWallpaper.visibility = if (isInitialLoading) View.INVISIBLE else View.VISIBLE
        }
    }

    private var loadingDialog: com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog? = null

    private fun onWallpaperClicked(item: BackgroundItem) {
        viewModel.onWallpaperClicked(item)
    }

    override fun observeData() {
        collectFlowSafely(viewModel.selectedBackgroundId) { selectedId ->
            wallpaperAdapter.updateSelectedBackground(selectedId)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.backgroundsPagingFlow.collectLatest(wallpaperAdapter::submitData)
                }
                launch {
                    viewModel.uiEvent.collect { event ->
                        when (event) {
                            is WallpaperListUiEvent.ShowLoading -> {
                                if (loadingDialog?.isAdded != true) {
                                    loadingDialog = com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog()
                                    loadingDialog?.show(parentFragmentManager, com.example.superlighting.ui.previewwallpaper.LoadingWallpaperDialog.TAG)
                                }
                            }
                            is WallpaperListUiEvent.DismissLoading -> {
                                loadingDialog?.dismissAllowingStateLoss()
                                loadingDialog = null
                            }
                            is WallpaperListUiEvent.NavigateToPreview -> {
                                safeNav(
                                    com.example.superlighting.R.id.action_wallpaper_to_preview_wallpaper,
                                    PreviewWallpaperNav.bundle(
                                        wallpaperId = event.wallpaperId,
                                        wallpaperSource = event.wallpaperSource,
                                        wallpaperThumb = event.wallpaperThumb,
                                        wallpaperType = event.wallpaperType
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
