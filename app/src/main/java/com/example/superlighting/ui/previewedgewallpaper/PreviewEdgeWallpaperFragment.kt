package com.example.superlighting.ui.previewedgewallpaper

import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil3.load
import com.example.superlighting.R
import com.example.superlighting.base.BaseFragment
import com.example.superlighting.databinding.FragmentPreviewEdgeWallpaperBinding
import com.example.superlighting.ui.previewedgewallpaper.adapter.PreviewEdgeOptionAdapter
import com.example.superlighting.ui.previewedgewallpaper.adapter.PreviewWallpaperOptionAdapter
import com.example.superlighting.util.gone
import com.example.superlighting.util.setOnSingleClickListener
import com.example.superlighting.util.visible
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PreviewEdgeWallpaperFragment : BaseFragment<FragmentPreviewEdgeWallpaperBinding>(
    FragmentPreviewEdgeWallpaperBinding::inflate
) {

    private val viewModel: PreviewEdgeWallpaperViewModel by viewModels()
    private var player: ExoPlayer? = null
    private var currentVideoSource: String? = null

    private val edgeAdapter by lazy {
        PreviewEdgeOptionAdapter { item ->
            viewModel.onEdgeOptionSelected(item.itemId)
        }
    }

    private val wallpaperAdapter by lazy {
        PreviewWallpaperOptionAdapter { item ->
            viewModel.onWallpaperSelected(item.id)
        }
    }

    override fun initView() {
        binding.btnBack.setOnSingleClickListener {
            findNavController().popBackStack()
        }

        binding.btnApply.setOnSingleClickListener {
            // TODO: apply flow will be handled in next phase
        }

        binding.tvTabEdge.setOnSingleClickListener {
            viewModel.onTabSelected(PreviewOptionTab.EDGE)
        }

        binding.tvTabWallpaper.setOnSingleClickListener {
            viewModel.onTabSelected(PreviewOptionTab.WALLPAPER)
        }

        binding.rvEdgeOptions.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = edgeAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }

        binding.rvWallpaperOptions.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = wallpaperAdapter
            itemAnimator = null
            setHasFixedSize(true)
        }
    }

    override fun observeData() {
        collectFlowSafely(viewModel.uiState) { state ->
            edgeAdapter.submitList(state.edgeOptions)
            edgeAdapter.updateSelection(state.selectedEdgeItemId)

            wallpaperAdapter.submitList(state.wallpaperOptions)
            wallpaperAdapter.updateSelection(state.selectedWallpaperId)

            renderPreviewTheme(state.previewBackgroundSource, state.previewBackgroundIsVideo)

            renderTabState(state.selectedTab)
            binding.progressLoading.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        }
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
    }

    override fun onDestroyView() {
        releasePlayer()
        super.onDestroyView()
    }

    private fun renderTabState(tab: PreviewOptionTab) {
        val activeColor = ContextCompat.getColor(requireContext(), R.color.highlight_green_start)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.neutral_400)

        if (tab == PreviewOptionTab.EDGE) {
            binding.tvTabEdge.setTextColor(activeColor)
            binding.tvTabWallpaper.setTextColor(inactiveColor)
            binding.rvEdgeOptions.visible()
            binding.rvWallpaperOptions.gone()
        } else {
            binding.tvTabEdge.setTextColor(inactiveColor)
            binding.tvTabWallpaper.setTextColor(activeColor)
            binding.rvEdgeOptions.gone()
            binding.rvWallpaperOptions.visible()
        }
    }

    private fun renderPreviewTheme(source: String, isVideo: Boolean) {
        if (source.isBlank()) {
            releasePlayer()
            binding.pvPreviewVideo.gone()
            binding.ivPreviewBackground.visible()
            binding.ivPreviewBackground.setImageDrawable(null)
            return
        }

        if (!isVideo) {
            releasePlayer()
            binding.pvPreviewVideo.gone()
            binding.ivPreviewBackground.visible()
            binding.ivPreviewBackground.load(source)
            return
        }

        binding.ivPreviewBackground.gone()
        binding.pvPreviewVideo.visible()
        startVideoPreview(source)
    }

    private fun startVideoPreview(source: String) {
        val exoPlayer = player ?: ExoPlayer.Builder(requireContext()).build().also { created ->
            created.repeatMode = Player.REPEAT_MODE_ONE
            binding.pvPreviewVideo.player = created
            player = created
        }

        if (currentVideoSource != source) {
            exoPlayer.setMediaItem(MediaItem.fromUri(source))
            exoPlayer.prepare()
            currentVideoSource = source
        }
        exoPlayer.playWhenReady = true
    }

    private fun releasePlayer() {
        binding.pvPreviewVideo.player = null
        player?.release()
        player = null
        currentVideoSource = null
    }
}
