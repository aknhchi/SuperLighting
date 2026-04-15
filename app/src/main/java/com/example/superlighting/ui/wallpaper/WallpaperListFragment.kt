package com.example.superlighting.ui.wallpaper

import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentWallpaperListBinding
import com.example.superlighting.ui.backgroundlibrary.adapter.BackgroundLibraryAdapter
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
                arguments = bundleOf(ARG_REMOTE_TYPE to remoteType)
            }
        }
    }

    private val viewModel: WallpaperListViewModel by viewModels()
    private lateinit var wallpaperAdapter: BackgroundLibraryAdapter

    override fun initView() {
        wallpaperAdapter = BackgroundLibraryAdapter(
            onClick = viewModel::onWallpaperSelected,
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

    override fun observeData() {
        collectFlowSafely(viewModel.selectedBackgroundId) { selectedId ->
            wallpaperAdapter.updateSelectedBackground(selectedId)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.backgroundsPagingFlow.collectLatest(wallpaperAdapter::submitData)
            }
        }
    }
}
